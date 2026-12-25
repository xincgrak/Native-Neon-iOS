import SwiftUI
import Combine

struct CombatScreen: View {
    let stage: StageSpec
    let customRoom: CustomRoomSpec?
    @ObservedObject var store: GameStore

    @State private var isPaused: Bool = false
    @State private var playerPos: CGPoint = CGPoint(x: 180, y: 320)
    @State private var playerHp: Double = 120
    @State private var ammo: Int = 16
    @State private var kills: Int = 0
    @State private var score: Int = 0
    @State private var wave: Int = 1
    @State private var moveOffset: CGSize = .zero
    @State private var fireDirection: CGVector = .init(dx: 1, dy: 0)
    @State private var isFiring: Bool = false
    @State private var driveRemaining: Double = 0
    @State private var driveCooldown: Double = 0
    @State private var enemies: [CombatEntity] = []
    @State private var bullets: [CombatBullet] = []
    @State private var fireCooldown: Double = 0
    @State private var isFinished: Bool = false
    @State private var victory: Bool = false

    private let timer = Timer.publish(every: 1.0 / 30.0, on: .main, in: .common).autoconnect()

    struct CombatEntity: Identifiable {
        let id = UUID()
        var pos: CGPoint
        var hp: Double
        var speed: CGFloat
    }

    struct CombatBullet: Identifiable {
        let id = UUID()
        var pos: CGPoint
        var vel: CGVector
        var color: Color
    }

    var body: some View {
        let weapon = WeaponCatalog.byId(store.selectedWeaponId)
        let wl = store.levels(for: weapon.id)
        let maxHp = store.playerStats.maxHealth
        let magSize = weapon.magSize(level: wl.level(for: .magSize))

        GeometryReader { geo in
            ZStack {
                // Tactical Arena Canvas
                Canvas { ctx, size in
                    ctx.fill(Path(CGRect(origin: .zero, size: size)), with: .color(.voidBlack))

                    // Neon grid
                    let step: CGFloat = 36
                    var grid = Path()
                    var x: CGFloat = 0
                    while x < size.width { grid.move(to: CGPoint(x: x, y: 0)); grid.addLine(to: CGPoint(x: x, y: size.height)); x += step }
                    var y: CGFloat = 0
                    while y < size.height { grid.move(to: CGPoint(x: 0, y: y)); grid.addLine(to: CGPoint(x: size.width, y: y)); y += step }
                    ctx.stroke(grid, with: .color(stage.themeColor.opacity(0.08)), lineWidth: 1)

                    // Bullets
                    for b in bullets {
                        let r: CGFloat = driveRemaining > 0 ? 5.5 : 4.0
                        let p = Path(ellipseIn: CGRect(x: b.pos.x - r, y: b.pos.y - r, width: r * 2, height: r * 2))
                        ctx.fill(p, with: .color(b.color))
                    }

                    // Enemies
                    for e in enemies {
                        let rect = CGRect(x: e.pos.x - 13, y: e.pos.y - 13, width: 26, height: 26)
                        ctx.fill(Path(roundedRect: rect, cornerRadius: 6), with: .color(.dangerCrimson.opacity(0.85)))
                        ctx.stroke(Path(roundedRect: rect, cornerRadius: 6), with: .color(.white.opacity(0.5)), lineWidth: 1)
                    }

                    // Player Operative
                    let glowColor: Color = driveRemaining > 0 ? .plasmaViolet : .neonCyan
                    let halo = Path(ellipseIn: CGRect(x: playerPos.x - 24, y: playerPos.y - 24, width: 48, height: 48))
                    ctx.fill(halo, with: .color(glowColor.opacity(driveRemaining > 0 ? 0.35 : 0.16)))
                    let bodyRect = CGRect(x: playerPos.x - 14, y: playerPos.y - 14, width: 28, height: 28)
                    ctx.fill(Path(ellipseIn: bodyRect), with: .color(glowColor))
                    ctx.stroke(Path(ellipseIn: bodyRect), with: .color(.white), lineWidth: 2)
                }
                .ignoresSafeArea()

                // HUD Overlay
                VStack {
                    HStack(alignment: .top) {
                        VStack(alignment: .leading, spacing: 6) {
                            Text(customRoom?.name ?? "\(stage.code) • \(stage.title)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(Color.textPrimary)
                            // HP Bar
                            GeometryReader { bar in
                                ZStack(alignment: .leading) {
                                    RoundedRectangle(cornerRadius: 4).fill(Color.gunmetalSurface)
                                    RoundedRectangle(cornerRadius: 4)
                                        .fill(Color.healthGreen)
                                        .frame(width: bar.size.width * min(max(playerHp / max(1, maxHp), 0), 1))
                                }
                            }
                            .frame(width: 150, height: 8)
                            Text("WAVE \(wave) • KILLS \(kills) • SCORE \(score)")
                                .font(NeonFont.labelSmall)
                                .foregroundStyle(Color.coinGold)
                        }
                        Spacer()
                        HStack(spacing: 8) {
                            Text("\(ammo)/\(magSize)")
                                .font(NeonFont.labelMedium)
                                .foregroundStyle(driveRemaining > 0 ? .plasmaViolet : .neonCyan)
                                .padding(.horizontal, 10)
                                .padding(.vertical, 8)
                                .tacticalCard(cornerRadius: 10, fill: .gunmetalSurface.opacity(0.88), border: .slateBorder)
                            Button { isPaused = true } label: {
                                Image(systemName: "pause.fill")
                                    .foregroundStyle(Color.textPrimary)
                                    .frame(width: 40, height: 40)
                                    .tacticalCard(cornerRadius: 10, fill: .gunmetalSurface.opacity(0.88), border: .slateBorder)
                            }
                        }
                    }
                    .padding(.horizontal, 16)
                    .padding(.top, 12)

                    Spacer()

                    // Virtual Dual Joysticks + Action Buttons
                    HStack(alignment: .bottom) {
                        // Move Joystick
                        ZStack {
                            Circle()
                                .fill(Color.gunmetalSurface.opacity(0.5))
                                .frame(width: 96, height: 96)
                                .overlay(Circle().strokeBorder(Color.neonCyan.opacity(0.45), lineWidth: 1.5))
                            Circle()
                                .fill(Color.neonCyan.opacity(0.85))
                                .frame(width: 36, height: 36)
                                .offset(moveOffset)
                        }
                        .gesture(
                            DragGesture()
                                .onChanged { value in
                                    let dx = min(max(value.translation.width, -34), 34)
                                    let dy = min(max(value.translation.height, -34), 34)
                                    moveOffset = CGSize(width: dx, height: dy)
                                }
                                .onEnded { _ in moveOffset = .zero }
                        )

                        Spacer()

                        // Drive Mode (5s / 2.5s cooldown consumable), Reload & Fire
                        VStack(alignment: .trailing, spacing: 10) {
                            HStack(spacing: 8) {
                                Button {
                                    activateDriveMode()
                                } label: {
                                    Text(
                                        driveRemaining > 0
                                        ? String(format: "DRIVE %.1fs", driveRemaining)
                                        : (driveCooldown > 0
                                           ? String(format: "CD %.1fs", driveCooldown)
                                           : "DRIVE x\(store.playerStats.driveCharges)")
                                    )
                                    .font(NeonFont.labelSmall)
                                    .foregroundStyle(Color.textPrimary)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 9)
                                    .tacticalCard(
                                        cornerRadius: 12,
                                        fill: driveRemaining > 0 ? .plasmaViolet : .gunmetalSurface.opacity(0.9),
                                        border: store.playerStats.driveCharges > 0 || driveRemaining > 0 ? .plasmaViolet : .slateBorder
                                    )
                                }
                                .disabled(driveRemaining > 0 || driveCooldown > 0 || store.playerStats.driveCharges <= 0)

                                Button {
                                    ammo = magSize
                                } label: {
                                    Image(systemName: "arrow.clockwise")
                                        .foregroundStyle(Color.neonCyan)
                                        .frame(width: 42, height: 42)
                                        .tacticalCard(cornerRadius: 12, fill: .gunmetalSurface.opacity(0.9), border: .neonCyan.opacity(0.5))
                                }
                            }

                            Circle()
                                .fill(isFiring ? Color.dangerCrimson : Color.dangerCrimson.opacity(0.75))
                                .frame(width: 82, height: 82)
                                .overlay(Circle().strokeBorder(Color.white.opacity(0.6), lineWidth: 2))
                                .overlay(Image(systemName: "scope").font(.system(size: 28)).foregroundStyle(.white))
                                .gesture(
                                    DragGesture(minimumDistance: 0)
                                        .onChanged { value in
                                            isFiring = true
                                            let dx = value.translation.width
                                            let dy = value.translation.height
                                            let len = hypot(dx, dy)
                                            if len > 6 {
                                                fireDirection = CGVector(dx: dx / len, dy: dy / len)
                                            }
                                        }
                                        .onEnded { _ in isFiring = false }
                                )
                        }
                    }
                    .padding(.horizontal, 20)
                    .padding(.bottom, 22)
                }

                // Pause Overlay
                if isPaused {
                    ZStack {
                        Color.black.opacity(0.72).ignoresSafeArea()
                        VStack(spacing: 14) {
                            Text("COMBAT PAUSED")
                                .font(NeonFont.headlineSmall)
                                .foregroundStyle(Color.textPrimary)
                            PrimaryNeonButton(title: "RESUME", icon: "play.fill") { isPaused = false }
                            PrimaryNeonButton(title: "EXIT TO MISSIONS", icon: "xmark", background: .gunmetalElevated, foreground: .textPrimary) {
                                store.selectTab(.missions)
                            }
                        }
                        .padding(24)
                        .tacticalCard(cornerRadius: 20, fill: .gunmetalSurface, border: .neonCyan.opacity(0.5))
                    }
                }

                // Result Overlay
                if isFinished {
                    ZStack {
                        Color.black.opacity(0.78).ignoresSafeArea()
                        VStack(spacing: 14) {
                            Text(victory ? "SECTOR CLEARED" : "MISSION FAILED")
                                .font(NeonFont.headlineMedium)
                                .foregroundStyle(victory ? .gemEmerald : .dangerCrimson)
                            Text("Eliminations: \(kills) • Score: \(score)")
                                .font(NeonFont.labelLarge)
                                .foregroundStyle(Color.textPrimary)
                            PrimaryNeonButton(title: "CLAIM & CONTINUE", icon: "checkmark.circle.fill", background: victory ? .gemEmerald : .neonCyan) {
                                store.completeCombat(victory: victory, stage: stage, kills: kills, score: score, bonusCoins: kills * 12, bonusGems: victory ? 3 : 0)
                            }
                        }
                        .padding(24)
                        .tacticalCard(cornerRadius: 22, fill: .gunmetalSurface, border: victory ? .gemEmerald : .dangerCrimson)
                    }
                }
            }
            .onAppear {
                playerPos = CGPoint(x: geo.size.width * 0.5, y: geo.size.height * 0.5)
                playerHp = maxHp
                ammo = magSize
                spawnWave(in: geo.size)
            }
            .onReceive(timer) { _ in
                guard !isPaused, !isFinished else { return }
                tick(size: geo.size, weapon: weapon, magSize: magSize)
            }
        }
    }

    private func activateDriveMode() {
        guard driveRemaining <= 0, driveCooldown <= 0, store.playerStats.driveCharges > 0 else { return }
        store.playerStats.driveCharges -= 1
        driveRemaining = PlayerUpgradeState.driveModeDurationSec
    }

    private func spawnWave(in size: CGSize) {
        let count = customRoom?.enemiesPerWave ?? (4 + wave * 2)
        enemies = (0..<count).map { _ in
            let edge = Int.random(in: 0...3)
            let p: CGPoint
            switch edge {
            case 0: p = CGPoint(x: CGFloat.random(in: 30...max(60, size.width - 30)), y: 50)
            case 1: p = CGPoint(x: CGFloat.random(in: 30...max(60, size.width - 30)), y: max(90, size.height - 80))
            case 2: p = CGPoint(x: 24, y: CGFloat.random(in: 80...max(120, size.height - 120)))
            default: p = CGPoint(x: max(60, size.width - 24), y: CGFloat.random(in: 80...max(120, size.height - 120)))
            }
            return CombatEntity(pos: p, hp: 40 + Double(wave) * 12, speed: CGFloat(1.3 + Double(wave) * 0.2))
        }
    }

    private func tick(size: CGSize, weapon: WeaponSpec, magSize: Int) {
        let dt = 1.0 / 30.0
        if driveRemaining > 0 {
            driveRemaining = max(0, driveRemaining - dt)
            if driveRemaining == 0 {
                driveCooldown = PlayerUpgradeState.driveModePostUseCooldownSec
            }
        } else if driveCooldown > 0 {
            driveCooldown = max(0, driveCooldown - dt)
        }

        // Move player
        let speed = CGFloat(store.playerStats.moveSpeed / 55.0) * (driveRemaining > 0 ? 1.3 : 1.0)
        playerPos.x = min(max(playerPos.x + (moveOffset.width / 34.0) * speed, 20), max(40, size.width - 20))
        playerPos.y = min(max(playerPos.y + (moveOffset.height / 34.0) * speed, 60), max(80, size.height - 40))

        // Auto-aim at nearest enemy if not dragging
        if let nearest = enemies.min(by: { hypot($0.pos.x - playerPos.x, $0.pos.y - playerPos.y) < hypot($1.pos.x - playerPos.x, $1.pos.y - playerPos.y) }) {
            let dx = nearest.pos.x - playerPos.x
            let dy = nearest.pos.y - playerPos.y
            let d = hypot(dx, dy)
            if d > 1 { fireDirection = CGVector(dx: dx / d, dy: dy / d) }
        }

        // Fire bullets
        fireCooldown = max(0, fireCooldown - dt)
        if isFiring && fireCooldown <= 0 && (ammo > 0 || driveRemaining > 0) {
            if driveRemaining <= 0 { ammo -= 1 }
            fireCooldown = driveRemaining > 0 ? 0.08 : weapon.fireInterval(level: store.levels(for: weapon.id).level(for: .fireRate))
            bullets.append(CombatBullet(
                pos: playerPos,
                vel: CGVector(dx: fireDirection.dx * 12, dy: fireDirection.dy * 12),
                color: driveRemaining > 0 ? .plasmaViolet : weapon.accent
            ))
            if ammo == 0 && driveRemaining <= 0 { ammo = magSize }
        }

        // Move bullets & check hits
        var aliveBullets: [CombatBullet] = []
        for var b in bullets {
            b.pos.x += b.vel.dx
            b.pos.y += b.vel.dy
            var hit = false
            for idx in enemies.indices {
                if hypot(enemies[idx].pos.x - b.pos.x, enemies[idx].pos.y - b.pos.y) < 18 {
                    enemies[idx].hp -= weapon.damage(level: store.levels(for: weapon.id).level(for: .damage)) * (driveRemaining > 0 ? 1.5 : 1.0)
                    hit = true
                    break
                }
            }
            if !hit && b.pos.x > 0 && b.pos.x < size.width && b.pos.y > 0 && b.pos.y < size.height {
                aliveBullets.append(b)
            }
        }
        bullets = aliveBullets

        let beforeCount = enemies.count
        enemies.removeAll { $0.hp <= 0 }
        let newKills = beforeCount - enemies.count
        if newKills > 0 {
            kills += newKills
            score += newKills * 150
        }

        // Move enemies toward player
        for idx in enemies.indices {
            let dx = playerPos.x - enemies[idx].pos.x
            let dy = playerPos.y - enemies[idx].pos.y
            let d = max(1, hypot(dx, dy))
            enemies[idx].pos.x += (dx / d) * enemies[idx].speed
            enemies[idx].pos.y += (dy / d) * enemies[idx].speed
            if d < 24 {
                playerHp -= 0.45 * (1.0 - store.playerStats.armorReduction)
            }
        }

        if playerHp <= 0 {
            victory = false
            isFinished = true
        } else if enemies.isEmpty {
            let maxWaves = customRoom?.isInfiniteWaves == true ? 999 : (customRoom?.waveCount ?? 3)
            if wave >= maxWaves {
                victory = true
                isFinished = true
            } else {
                wave += 1
                spawnWave(in: size)
            }
        }
    }
}
