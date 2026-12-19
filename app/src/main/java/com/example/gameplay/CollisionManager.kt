package com.example.gameplay

import com.example.entities.Boss
import com.example.entities.Enemy
import com.example.entities.Player
import com.example.levels.HazardDef
import com.example.levels.HazardType
import com.example.levels.PlatformDef
import com.example.levels.PlatformType
import kotlin.math.abs
import kotlin.math.sin

class CollisionManager {
    fun platformCurrentX(p: PlatformDef, worldTime: Float): Float {
        return if (p.type == PlatformType.MOVING_H) {
            p.x + sin(worldTime * p.moveSpeed + p.phase) * p.moveRange
        } else p.x
    }

    fun platformCurrentY(p: PlatformDef, worldTime: Float): Float {
        return if (p.type == PlatformType.MOVING_V) {
            p.y + sin(worldTime * p.moveSpeed + p.phase) * p.moveRange
        } else p.y
    }

    fun overlaps(
        ax: Float, ay: Float, aw: Float, ah: Float,
        bx: Float, by: Float, bw: Float, bh: Float,
    ): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }

    fun resolvesLanding(
        player: Player,
        prevBottom: Float,
        platX: Float,
        platY: Float,
        platW: Float,
        platH: Float,
    ): Boolean {
        val horizontalOverlap = player.right - 6f > platX && player.left + 6f < platX + platW
        if (!horizontalOverlap) return false
        return player.vy >= 0f && prevBottom <= platY + 26f && player.bottom >= platY && player.top < platY + platH
    }

    fun hitsHazard(player: Player, h: HazardDef, worldTime: Float): Boolean {
        val hx: Float
        val hy: Float
        val hw: Float
        val hh: Float

        when (h.type) {
            HazardType.LOW_GATE_SLIDE -> {
                // Sliding safely clears underneath!
                if (player.isSliding || player.isRolling) return false
                hx = h.x + 8f
                hy = h.y
                hw = h.width - 16f
                hh = h.height
            }
            HazardType.LAVA_GEYSER -> {
                val cycle = sin(worldTime * 2.2f + h.phase)
                if (cycle < 0.2f) return false
                val rise = (cycle - 0.2f) / 0.8f * 115f
                hx = h.x + 8f
                hy = h.y - rise
                hw = h.width - 16f
                hh = h.height + rise
            }
            HazardType.FALLING_ICICLE -> {
                val t = ((worldTime * 0.9f + h.phase) % 2.4f)
                val drop = if (t < 1.1f) 0f else ((t - 1.1f) * 260f).coerceAtMost(210f)
                hx = h.x + 8f
                hy = h.y + drop
                hw = h.width - 16f
                hh = h.height
            }
            HazardType.ROTATING_SAW -> {
                hx = h.x + 8f
                hy = h.y + 8f
                hw = h.width - 16f
                hh = h.height - 16f
            }
            HazardType.SPIKE -> {
                hx = h.x + 6f
                hy = h.y + 6f
                hw = h.width - 12f
                hh = h.height - 6f
            }
        }

        val padX = 10f
        val padY = 6f
        return overlaps(
            player.left + padX, player.top + padY,
            player.width - padX * 2f, player.height - padY,
            hx, hy, hw, hh,
        )
    }

    fun isPlayerStompingEnemy(player: Player, enemy: Enemy): Boolean {
        if (!enemy.type.stompSafe) return false
        return player.vy > -40f && (player.bottom - 18f) <= enemy.centerY
    }

    fun isPlayerStompingBoss(player: Player, boss: Boss): Boolean {
        return player.vy > -20f && (player.bottom - 22f) <= boss.top + 48f &&
            abs(player.centerX - boss.centerX) < boss.width * 0.65f
    }
}
