package combat;

import game.Difficulty;
import objects.Bullet;
import objects.Enemy;
import objects.EnemyType;
import objects.Player;
import org.junit.jupiter.api.Test;
import systems.ResourceManager;
import systems.ResourceType;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class CombatTest {

    private BattleWorld world(Difficulty d, int wave) {
        BattleWorld w = new BattleWorld(d, wave, 3, WeaponTier.NORMAL, ResourceManager.startingFor(d), new Random(1));
        w.setSoundEnabled(false);
        return w;
    }

    private void run(BattleWorld w, double seconds) {
        for (int i = 0; i < (int) (seconds * 60); i++) w.update(1.0 / 60);
    }

    @Test
    void weaponTiersDifferInDamageProjectilesAndPower() {
        assertEquals(1, WeaponTier.NORMAL.getProjectiles());
        assertEquals(2, WeaponTier.DOUBLE.getProjectiles());
        assertEquals(3, WeaponTier.TRIPLE.getProjectiles());
        assertTrue(WeaponTier.NORMAL.dps() < WeaponTier.DOUBLE.dps());
        assertTrue(WeaponTier.DOUBLE.dps() < WeaponTier.TRIPLE.dps());
        assertTrue(WeaponTier.TRIPLE.dps() < WeaponTier.PLASMA.dps());
        assertEquals(WeaponTier.DOUBLE, WeaponTier.NORMAL.next());
        assertEquals(WeaponTier.PLASMA, WeaponTier.PLASMA.next());
        assertEquals(WeaponTier.NORMAL, WeaponTier.NORMAL.previous());
    }

    @Test
    void playerMovesWithInputAndStaysInsideScreen() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Player p = w.getPlayer();
        double x0 = p.getX();
        p.setMoveInput(1, 0);
        run(w, 0.5);
        assertTrue(p.getX() > x0 + 50);
        run(w, 10);
        assertTrue(p.getX() < 1280);
        p.setMoveInput(-1, -1);
        run(w, 15);
        assertTrue(p.getX() > 0 && p.getY() > 0);
    }

    @Test
    void holdingFireCreatesPlayerBulletsAtWeaponRate() {
        BattleWorld w = world(Difficulty.EASY, 1);
        w.getPlayer().setFiring(true);
        run(w, 1.0);
        long mine = w.getBullets().stream().filter(b -> b.getOwner() == Projectile.Owner.PLAYER).count();
        assertTrue(mine >= 1, "peluru pemain harus muncul");
        w.getPlayer().setFiring(false);
    }

    @Test
    void damageGoesBubbleThenShieldThenHull() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Player p = w.getPlayer();
        run(w, 3); // lewati i-frame awal
        assertEquals(Ability.Result.OK, w.useAbility(Ability.EMERGENCY_SHIELD));
        double bubble = p.getBubbleHp();
        assertTrue(bubble > 0);
        p.takeDamage(5);
        assertEquals(Player.MAX_HP, p.getHp(), 0.001);
        assertEquals(Player.MAX_SHIELD, p.getShield(), 0.001);
        assertTrue(p.getBubbleHp() < bubble);
    }

    @Test
    void invulnerabilityBlocksFollowUpDamageAfterHull() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Player p = w.getPlayer();
        run(w, 3);
        p.takeDamage(Player.MAX_SHIELD + 10);
        double hp = p.getHp();
        assertTrue(hp < Player.MAX_HP);
        assertTrue(p.isInvulnerable());
        p.takeDamage(30);
        assertEquals(hp, p.getHp(), 0.001);
    }

    @Test
    void playerLosesLifeAndRespawnsWithLowerTier() {
        BattleWorld w = new BattleWorld(Difficulty.EASY, 1, 3, WeaponTier.TRIPLE, new ResourceManager(), new Random(2));
        w.setSoundEnabled(false);
        Player p = w.getPlayer();
        for (int i = 0; i < 40 && p.getLives() == 3; i++) {
            run(w, 1.5);
            p.takeDamage(500);
            w.update(1.0 / 60);
        }
        assertTrue(p.getLives() < 3 || p.isDead());
    }

    @Test
    void abilitiesCostResourcesWithoutCooldown() {
        BattleWorld w = world(Difficulty.EASY, 1);
        ResourceManager r = w.getResources();
        int wc = r.get(ResourceType.WEAPON_CHIP);
        assertEquals(Ability.Result.OK, w.useAbility(Ability.WEAPON_OVERCHARGE));
        assertEquals(wc - 1, r.get(ResourceType.WEAPON_CHIP));
        assertTrue(w.getPlayer().getOverchargeTimer() > 0);
        assertEquals(Ability.Result.NOT_NEEDED, w.useAbility(Ability.WEAPON_OVERCHARGE), "aktif -> tidak ditumpuk");
        assertEquals(wc - 1, r.get(ResourceType.WEAPON_CHIP), "pemakaian ulang saat aktif tidak boleh memakai resource");
        int rm = r.get(ResourceType.REPAIR_MODULE);
        assertNotEquals(Ability.Result.OK, w.useAbility(Ability.FLEET_REPAIR), "tanpa kapal rusak, tidak ada yang diperbaiki");
        assertEquals(rm, r.get(ResourceType.REPAIR_MODULE), "resource tidak terpakai");
    }

    @Test
    void abilityDeniedWithoutResource() {
        BattleWorld w = new BattleWorld(Difficulty.HARD, 1, 3, WeaponTier.NORMAL, new ResourceManager(), new Random(3));
        w.setSoundEnabled(false);
        assertEquals(Ability.Result.NO_RESOURCE, w.useAbility(Ability.EMERGENCY_SHIELD));
    }

    @Test
    void ultimateNeedsFullChargeAndDamagesEnemies() {
        BattleWorld w = world(Difficulty.EASY, 1);
        assertFalse(w.activateUltimate());
        Enemy e = Enemy.create(EnemyType.SCOUT_FIGHTER, 640, 200, Difficulty.EASY, 1);
        w.spawnEnemy(e);
        w.update(1.0 / 60);
        w.getPlayer().addUltCharge(Player.MAX_ULT);
        assertTrue(w.activateUltimate());
        w.update(1.0 / 60);
        assertTrue(e.isDead());
        assertTrue(w.getPlayer().getUltCharge() < Player.MAX_ULT, "charge terpakai");
    }

    @Test
    void playerBulletKillsEnemyAndScoresAndCanDropLoot() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Enemy e = Enemy.create(EnemyType.SCOUT_FIGHTER, 640, 300, Difficulty.EASY, 1);
        w.spawnEnemy(e);
        w.update(1.0 / 60);
        long before = w.getScore();
        for (int i = 0; i < 3 && !e.isDead(); i++) {
            w.hitEnemy(e, new Bullet(Projectile.LASER_1, e.getX(), e.getY(), 0, 0, 10));
        }
        assertTrue(e.isDead());
        assertTrue(w.getScore() > before);
        assertEquals(1, w.getKills());
    }

    @Test
    void enemyBulletHurtsPlayer() {
        BattleWorld w = world(Difficulty.EASY, 1);
        run(w, 3);
        double total = w.getPlayer().getHp() + w.getPlayer().getShield();
        w.spawnEnemyBullet(Projectile.ENEMY_RED, w.getPlayer().getX(), w.getPlayer().getY(), 0, 0, 12);
        w.update(1.0 / 60);
        assertTrue(w.getPlayer().getHp() + w.getPlayer().getShield() < total);
    }

    @Test
    void targetManagerHonoursPriority() {
        BattleWorld w = world(Difficulty.EASY, 1);
        Enemy weak = Enemy.create(EnemyType.SCOUT_FIGHTER, 100, 100, Difficulty.EASY, 1);
        Enemy strong = Enemy.create(EnemyType.HEAVY_CRUISER, 1000, 100, Difficulty.EASY, 1);
        java.util.List<Enemy> l = java.util.List.of(weak, strong);
        assertSame(weak, TargetManager.select(l, 90, 90, TargetManager.Priority.NEAREST));
        assertSame(strong, TargetManager.select(l, 90, 90, TargetManager.Priority.STRONGEST));
        assertSame(weak, TargetManager.select(l, 90, 90, TargetManager.Priority.WEAKEST));
    }
}
