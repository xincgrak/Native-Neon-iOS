import Foundation
import CryptoKit
import Security

/// Cryptographic shared-key authentication for Hosted LAN rooms (iOS CryptoKit port of LanCryptoAuth.kt).
/// Uses a 256-bit random shared key generated per hosted room and HMAC-SHA256 challenge-response
/// so the raw key is never broadcast in Bonjour/mDNS discovery or sent on the wire on join.
enum LanCryptoAuth {
    static let keyBytes = 32
    static let nonceBytes = 32
    static let proofBytes = 32
    static let algorithmLabel = "HMAC-SHA256"

    static func generateSharedKey() -> String {
        var bytes = [UInt8](repeating: 0, count: keyBytes)
        let status = SecRandomCopyBytes(kSecRandomDefault, keyBytes, &bytes)
        if status != errSecSuccess {
            for i in 0..<keyBytes { bytes[i] = UInt8.random(in: 0...255) }
        }
        return formatKey(bytesToHex(Data(bytes)))
    }

    static func generateChallengeNonce() -> String {
        var bytes = [UInt8](repeating: 0, count: nonceBytes)
        let status = SecRandomCopyBytes(kSecRandomDefault, nonceBytes, &bytes)
        if status != errSecSuccess {
            for i in 0..<nonceBytes { bytes[i] = UInt8.random(in: 0...255) }
        }
        return bytesToHex(Data(bytes))
    }

    static func normalizeKey(_ rawInput: String) -> String {
        rawInput
            .filter { !$0.isWhitespace && $0 != "-" }
            .lowercased()
    }

    static func formatKey(_ rawHex: String) -> String {
        let clean = normalizeKey(rawHex)
        guard clean.count == keyBytes * 2 else { return rawInputTrimmed(rawHex) }
        let upper = Array(clean.uppercased())
        var chunks: [String] = []
        var idx = 0
        while idx < upper.count {
            let end = min(idx + 8, upper.count)
            chunks.append(String(upper[idx..<end]))
            idx += 8
        }
        return chunks.joined(separator: "-")
    }

    private static func rawInputTrimmed(_ s: String) -> String {
        s.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    static func decodeKeyBytes(_ rawKey: String) -> Data? {
        let clean = normalizeKey(rawKey)
        guard clean.count == keyBytes * 2 else { return nil }
        return hexToBytes(clean)
    }

    static func isValidKeyFormat(_ rawKey: String) -> Bool {
        decodeKeyBytes(rawKey) != nil
    }

    static func isValidNonceFormat(_ nonceHex: String) -> Bool {
        let clean = nonceHex.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
        return clean.count == nonceBytes * 2 && hexToBytes(clean) != nil
    }

    static func computeProof(
        keyBytes: Data,
        challengeNonceHex: String,
        username: String,
        idCode: String
    ) -> String {
        let payload = "\(challengeNonceHex.trimmingCharacters(in: .whitespacesAndNewlines).lowercased())|\(username.trimmingCharacters(in: .whitespacesAndNewlines).lowercased())|\(idCode.trimmingCharacters(in: .whitespacesAndNewlines))"
        let key = SymmetricKey(data: keyBytes)
        let mac = HMAC<SHA256>.authenticationCode(for: Data(payload.utf8), using: key)
        return bytesToHex(Data(mac))
    }

    static func verifyProof(
        keyBytes: Data,
        challengeNonceHex: String,
        username: String,
        idCode: String,
        candidateProofHex: String
    ) -> Bool {
        guard keyBytes.count == Self.keyBytes,
              isValidNonceFormat(challengeNonceHex),
              let candidate = hexToBytes(candidateProofHex.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()),
              candidate.count == proofBytes else {
            return false
        }
        let expectedHex = computeProof(
            keyBytes: keyBytes,
            challengeNonceHex: challengeNonceHex,
            username: username,
            idCode: idCode
        )
        guard let expected = hexToBytes(expectedHex), expected.count == candidate.count else {
            return false
        }
        // Constant-time comparison
        var diff: UInt8 = 0
        for i in 0..<expected.count {
            diff |= expected[i] ^ candidate[i]
        }
        return diff == 0
    }

    private static func bytesToHex(_ data: Data) -> String {
        data.map { String(format: "%02x", $0) }.joined()
    }

    private static func hexToBytes(_ hex: String) -> Data? {
        guard hex.count % 2 == 0 else { return nil }
        var data = Data(capacity: hex.count / 2)
        var index = hex.startIndex
        while index < hex.endIndex {
            let nextIndex = hex.index(index, offsetBy: 2)
            guard let byte = UInt8(hex[index..<nextIndex], radix: 16) else { return nil }
            data.append(byte)
            index = nextIndex
        }
        return data
    }
}
