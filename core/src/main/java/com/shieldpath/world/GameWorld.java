package com.shieldpath.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.physics.box2d.*;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.shieldpath.assets.Assets;
import com.shieldpath.config.GameConfig;
import com.shieldpath.input.InputState;

/**
 * Owns the Box2D simulation, entities (Forest + Red Quarry), safe deferred contact resolution,
 * Shield Block / Parry / Pogo, RevoluteJoint SwingBridges, RollingBoulders, Horned Rams,
 * hitstop, screen shake, particle effects, and 0.26s 1-HP instant retry.
 */
public class GameWorld implements Disposable {
    public World box2d;
    public LevelData level;
    public Player player;

    public final Array<ArcherEnemy> archers = new Array<>();
    public final Array<ArrowProjectile> arrows = new Array<>();
    public final Array<TargetButton> targets = new Array<>();
    public final Array<Door> doors = new Array<>();
    public final Array<FragileCrystal> crystals = new Array<>();
    public final Array<SwingBridge> bridges = new Array<>();
    public final Array<BoulderSpawner> boulderSpawners = new Array<>();
    public final Array<RollingBoulder> boulders = new Array<>();
    public final Array<RamEnemy> rams = new Array<>();
    public final Array<WaterGeyser> geysers = new Array<>();
    public final Array<MovingPlatform> movingPlatforms = new Array<>();
    public final Array<CrumblePlatform> crumblePlatforms = new Array<>();
    public final Array<WindRing> windRings = new Array<>();
    public final Array<SunPrism> prisms = new Array<>();
    public BossEnemy boss = null;
    public final ParticleSystem particles = new ParticleSystem();

    public float exitX, exitY;
    public float screenShake = 0f;
    public float hitstopTimer = 0f;
    public float respawnTimer = -1f;
    public float levelClearTimer = -1f;
    public float worldTime = 0f;

    public boolean shieldUnlocked = true;
    public boolean upParryUnlocked = true;
    public boolean pogoUnlocked = false;
    public boolean glideUnlocked = false;
    public int totalDeaths = 0;
    public int totalParries = 0;
    public boolean levelCompleted = false;

    private final Assets assets;
    private final Array<Runnable> deferredActions = new Array<>();
    private float physicsAccumulator = 0f;

    public GameWorld(Assets assets) {
        this.assets = assets;
    }

    public void loadLevel(LevelData levelData) {
        disposeWorld();
        this.level = levelData;
        this.box2d = new World(new Vector2(0f, GameConfig.GRAVITY), true);
        this.archers.clear();
        this.arrows.clear();
        this.targets.clear();
        this.doors.clear();
        this.crystals.clear();
        this.bridges.clear();
        this.boulderSpawners.clear();
        this.boulders.clear();
        this.rams.clear();
        this.geysers.clear();
        this.movingPlatforms.clear();
        this.crumblePlatforms.clear();
        this.windRings.clear();
        this.prisms.clear();
        this.boss = null;
        this.particles.clear();
        this.deferredActions.clear();

        this.screenShake = 0f;
        this.hitstopTimer = 0f;
        this.respawnTimer = -1f;
        this.levelClearTimer = -1f;
        this.levelCompleted = false;
        this.physicsAccumulator = 0f;

        buildGeometryFromGrid();
        setupContactListener();
    }

    private void buildGeometryFromGrid() {
        float spawnX = 2.5f, spawnY = 2.5f;
        exitX = level.width - 2.5f;
        exitY = 2.5f;

        // Merge horizontal solid terrain runs ('#'/'S'), thin wood ('='), and RevoluteJoint bridges ('~')
        for (int y = 0; y < level.height; y++) {
            int runStart = -1;
            for (int x = 0; x <= level.width; x++) {
                char tc = (x < level.width) ? level.tileAt(x, y) : '.';
                boolean solid = (tc == '#' || tc == 'S');
                if (solid && runStart < 0) {
                    runStart = x;
                } else if (!solid && runStart >= 0) {
                    createSolidRun(runStart, x - 1, y, 0f, 1f);
                    runStart = -1;
                }
            }

            int woodStart = -1;
            for (int x = 0; x <= level.width; x++) {
                char tc = (x < level.width) ? level.tileAt(x, y) : '.';
                boolean wood = (tc == '=');
                if (wood && woodStart < 0) {
                    woodStart = x;
                } else if (!wood && woodStart >= 0) {
                    createSolidRun(woodStart, x - 1, y, 0.5f, 0.5f, "wood_oneway");
                    woodStart = -1;
                }
            }

            int bridgeStart = -1;
            for (int x = 0; x <= level.width; x++) {
                char tc = (x < level.width) ? level.tileAt(x, y) : '.';
                boolean br = (tc == '~');
                if (br && bridgeStart < 0) {
                    bridgeStart = x;
                } else if (!br && bridgeStart >= 0) {
                    bridges.add(new SwingBridge(box2d, bridgeStart, x - 1, y));
                    bridgeStart = -1;
                }
            }

            int crumbleStart = -1;
            for (int x = 0; x <= level.width; x++) {
                char tc = (x < level.width) ? level.tileAt(x, y) : '.';
                boolean cr = (tc == 'X');
                if (cr && crumbleStart < 0) {
                    crumbleStart = x;
                } else if (!cr && crumbleStart >= 0) {
                    crumblePlatforms.add(new CrumblePlatform(box2d, crumbleStart, x - 1, y));
                    crumbleStart = -1;
                }
            }
        }

        // Spawn interactive entities & hazards
        for (int y = 0; y < level.height; y++) {
            for (int x = 0; x < level.width; x++) {
                char c = level.tileAt(x, y);
                switch (c) {
                    case 'P':
                        spawnX = x + 0.5f;
                        spawnY = y + 0.72f;
                        break;
                    case 'E':
                        exitX = x + 0.5f;
                        exitY = y + 1.0f;
                        createExitSensor(exitX, y + 1.1f);
                        break;
                    case 'A':
                        archers.add(new ArcherEnemy(box2d, x + 0.5f, y + 0.65f, -1, (archers.size % 3) * 0.55f));
                        break;
                    case 'a':
                        archers.add(new ArcherEnemy(box2d, x + 0.5f, y + 0.65f, 1, (archers.size % 3) * 0.55f));
                        break;
                    case 'O':
                        boulderSpawners.add(new BoulderSpawner(x, y, -1, 0.65f + (boulderSpawners.size % 3) * 0.7f));
                        break;
                    case 'o':
                        boulderSpawners.add(new BoulderSpawner(x, y, 1, 0.65f + (boulderSpawners.size % 3) * 0.7f));
                        break;
                    case 'R':
                        rams.add(new RamEnemy(box2d, x + 0.5f, y + 0.52f, -1));
                        break;
                    case 'r':
                        rams.add(new RamEnemy(box2d, x + 0.5f, y + 0.52f, 1));
                        break;
                    case 'T':
                        targets.add(new TargetButton(box2d, x, y));
                        break;
                    case 'D':
                        doors.add(new Door(box2d, x, y));
                        break;
                    case 'C':
                        crystals.add(new FragileCrystal(box2d, x, y));
                        break;
                    case 'G':
                        geysers.add(new WaterGeyser(x, y, level));
                        break;
                    case 'M':
                        movingPlatforms.add(new MovingPlatform(box2d, x, y, false, level));
                        break;
                    case 'm':
                        movingPlatforms.add(new MovingPlatform(box2d, x, y, true, level));
                        break;
                    case '@':
                        windRings.add(new WindRing(x, y));
                        break;
                    case '/':
                        prisms.add(new SunPrism(box2d, x, y, true));
                        break;
                    case '\\':
                        prisms.add(new SunPrism(box2d, x, y, false));
                        break;
                    case 'K':
                        boss = new BossEnemy(box2d, x + 0.5f, y + 1.0f);
                        break;
                    case '^':
                    case 'v':
                    case '<':
                    case '>':
                        createSpikeSensor(x, y, c);
                        break;
                    default:
                        break;
                }
            }
        }

        player = new Player(box2d, spawnX, spawnY);
    }

    private void createSolidRun(int x0, int x1, int y, float yOffset, float height) {
        createSolidRun(x0, x1, y, yOffset, height, "ground");
    }

    private void createSolidRun(int x0, int x1, int y, float yOffset, float height, String tag) {
        float w = (x1 - x0 + 1);
        float cx = x0 + w * 0.5f;
        float cy = y + yOffset + height * 0.5f;

        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(cx, cy);
        Body b = box2d.createBody(bd);
        b.setUserData(tag);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(w * 0.5f, height * 0.5f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.friction = 0.0f;
        fd.filter.categoryBits = GameConfig.BIT_GROUND;
        fd.filter.maskBits = (short) (
            GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR |
            GameConfig.BIT_ENEMY | GameConfig.BIT_BOULDER |
            GameConfig.BIT_ARROW_ENEMY | GameConfig.BIT_ARROW_PARRIED
        );
        b.createFixture(fd).setUserData(tag);
        shape.dispose();
    }

    private void createSpikeSensor(int gx, int gy, char dir) {
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        float ox = 0.5f, oy = 0.5f, hx = 0.36f, hy = 0.24f;
        if (dir == '^') { oy = 0.26f; hx = 0.36f; hy = 0.22f; }
        else if (dir == 'v') { oy = 0.74f; hx = 0.36f; hy = 0.22f; }
        else if (dir == '<') { ox = 0.74f; hx = 0.22f; hy = 0.36f; }
        else if (dir == '>') { ox = 0.26f; hx = 0.22f; hy = 0.36f; }

        bd.position.set(gx + ox, gy + oy);
        Body b = box2d.createBody(bd);
        String tag = (dir == '^') ? "spike_up" : "spike";
        b.setUserData(tag);

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(hx, hy);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_HAZARD;
        fd.filter.maskBits = (short) (GameConfig.BIT_PLAYER | GameConfig.BIT_SENSOR);
        b.createFixture(fd).setUserData(tag);
        shape.dispose();
    }

    private void createExitSensor(float x, float y) {
        BodyDef bd = new BodyDef();
        bd.type = BodyDef.BodyType.StaticBody;
        bd.position.set(x, y);
        Body b = box2d.createBody(bd);
        b.setUserData("exit");

        PolygonShape shape = new PolygonShape();
        shape.setAsBox(0.65f, 1.05f);
        FixtureDef fd = new FixtureDef();
        fd.shape = shape;
        fd.isSensor = true;
        fd.filter.categoryBits = GameConfig.BIT_EXIT;
        fd.filter.maskBits = GameConfig.BIT_PLAYER;
        b.createFixture(fd).setUserData("exit");
        shape.dispose();
    }

    private void setupContactListener() {
        box2d.setContactListener(new ContactListener() {
            @Override
            public void beginContact(Contact contact) {
                Fixture a = contact.getFixtureA();
                Fixture b = contact.getFixtureB();
                handleContactBegin(a, b);
                handleContactBegin(b, a);
            }

            @Override
            public void endContact(Contact contact) {
                Fixture a = contact.getFixtureA();
                Fixture b = contact.getFixtureB();
                handleContactEnd(a, b);
                handleContactEnd(b, a);
            }

            @Override
            public void preSolve(Contact contact, Manifold oldManifold) {
                Fixture a = contact.getFixtureA();
                Fixture b = contact.getFixtureB();
                Object uda = a.getUserData();
                Object udb = b.getUserData();

                Fixture wood = "wood_oneway".equals(uda) ? a : ("wood_oneway".equals(udb) ? b : null);
                if (wood == null) return;
                Fixture other = (wood == a) ? b : a;
                Object oud = other.getUserData();
                float platTop = wood.getBody().getPosition().y + 0.25f;

                if ("player_body".equals(oud)) {
                    float feetY = player.getY() - GameConfig.PLAYER_HEIGHT * 0.5f;
                    if (feetY < platTop - 0.14f || player.body.getLinearVelocity().y > 0.6f) {
                        contact.setEnabled(false);
                    }
                } else if (oud instanceof RamEnemy) {
                    RamEnemy ram = (RamEnemy) oud;
                    if (ram.getY() - 0.44f < platTop - 0.14f || ram.body.getLinearVelocity().y > 0.6f) {
                        contact.setEnabled(false);
                    }
                } else if (oud instanceof RollingBoulder) {
                    RollingBoulder bld = (RollingBoulder) oud;
                    if (bld.getY() - GameConfig.BOULDER_RADIUS < platTop - 0.16f || bld.body.getLinearVelocity().y > 0.6f) {
                        contact.setEnabled(false);
                    }
                }
            }
            @Override public void postSolve(Contact contact, ContactImpulse impulse) {}
        });
    }

    private void handleContactBegin(Fixture self, Fixture other) {
        Object ud = self.getUserData();
        Object oud = other.getUserData();

        // Player foot/wall sensors
        if ("player_foot".equals(ud) && !other.isSensor()) {
            if ("wood_oneway".equals(oud)) {
                player.woodContacts++;
            } else {
                player.groundContacts++;
                if (oud instanceof MovingPlatform) {
                    player.standingPlatform = (MovingPlatform) oud;
                } else if (oud instanceof CrumblePlatform) {
                    CrumblePlatform cp = (CrumblePlatform) oud;
                    deferredActions.add(cp::triggerShake);
                }
            }
            return;
        }
        if ("player_wall_left".equals(ud) && !other.isSensor() && !"wood_oneway".equals(oud)) {
            player.leftWallContacts++;
            return;
        }
        if ("player_wall_right".equals(ud) && !other.isSensor() && !"wood_oneway".equals(oud)) {
            player.rightWallContacts++;
            return;
        }

        // Dedicated underfoot Shield Bounce / Pogo sensor (works via Smart Air Shield or Down+Shield!)
        if ("player_pogo".equals(ud)) {
            if (player.isPogoReady(pogoUnlocked) && player.body.getLinearVelocity().y <= 3.5f) {
                if ("spike_up".equals(oud)) {
                    deferredActions.add(this::onPlayerPogoSpike);
                } else if (oud instanceof RollingBoulder) {
                    RollingBoulder boulder = (RollingBoulder) oud;
                    deferredActions.add(() -> onPlayerPogoBoulder(boulder));
                } else if (oud instanceof RamEnemy) {
                    RamEnemy ram = (RamEnemy) oud;
                    deferredActions.add(() -> onPlayerPogoRam(ram));
                } else if (oud instanceof ArcherEnemy) {
                    ArcherEnemy archer = (ArcherEnemy) oud;
                    deferredActions.add(() -> onPlayerPogoArcher(archer));
                } else if (oud instanceof BossEnemy) {
                    BossEnemy b = (BossEnemy) oud;
                    deferredActions.add(() -> onPlayerPogoBoss(b));
                }
            }
            return;
        }

        // Player body collisions
        if ("player_body".equals(ud)) {
            if ("spike_up".equals(oud)) {
                if (player.pogoGraceTimer > 0f) return;
                if (player.isPogoReady(pogoUnlocked) && player.body.getLinearVelocity().y <= 3.5f) {
                    deferredActions.add(this::onPlayerPogoSpike);
                } else {
                    deferredActions.add(this::killPlayer);
                }
            } else if ("spike".equals(oud)) {
                deferredActions.add(this::killPlayer);
            } else if ("exit".equals(oud)) {
                deferredActions.add(this::reachExit);
            } else if (oud instanceof ArrowProjectile) {
                ArrowProjectile arrow = (ArrowProjectile) oud;
                deferredActions.add(() -> onArrowHitPlayer(arrow));
            } else if (oud instanceof ArcherEnemy) {
                ArcherEnemy archer = (ArcherEnemy) oud;
                deferredActions.add(() -> onPlayerTouchArcher(archer));
            } else if (oud instanceof RollingBoulder) {
                RollingBoulder boulder = (RollingBoulder) oud;
                deferredActions.add(() -> onBoulderHitPlayer(boulder));
            } else if (oud instanceof RamEnemy) {
                RamEnemy ram = (RamEnemy) oud;
                deferredActions.add(() -> onPlayerTouchRam(ram));
            } else if (oud instanceof BossEnemy) {
                BossEnemy b = (BossEnemy) oud;
                deferredActions.add(() -> onPlayerTouchBoss(b));
            }
            return;
        }

        // Arrow collisions
        if (ud instanceof ArrowProjectile) {
            ArrowProjectile arrow = (ArrowProjectile) ud;
            if ("ground".equals(oud) || "bridge_plank".equals(oud) || (oud instanceof Door && !((Door) oud).open)) {
                deferredActions.add(() -> destroyArrow(arrow, true));
            } else if (oud instanceof FragileCrystal) {
                FragileCrystal crystal = (FragileCrystal) oud;
                deferredActions.add(() -> onArrowHitCrystal(arrow, crystal));
            } else if (oud instanceof ArcherEnemy && arrow.parried) {
                ArcherEnemy archer = (ArcherEnemy) oud;
                deferredActions.add(() -> onParriedArrowHitArcher(arrow, archer));
            } else if (oud instanceof RamEnemy && arrow.parried) {
                RamEnemy ram = (RamEnemy) oud;
                deferredActions.add(() -> onParriedArrowHitRam(arrow, ram));
            } else if (oud instanceof BossEnemy && arrow.parried) {
                BossEnemy b = (BossEnemy) oud;
                deferredActions.add(() -> onParriedArrowHitBoss(arrow, b));
            } else if (oud instanceof TargetButton && arrow.parried) {
                TargetButton btn = (TargetButton) oud;
                deferredActions.add(() -> onParriedArrowHitTarget(arrow, btn));
            } else if (oud instanceof SunPrism && arrow.parried) {
                SunPrism pr = (SunPrism) oud;
                deferredActions.add(() -> onParriedArrowHitPrism(arrow, pr));
            }
            return;
        }

        // Rolling Boulder collisions
        if (ud instanceof RollingBoulder) {
            RollingBoulder boulder = (RollingBoulder) ud;
            if (oud instanceof FragileCrystal) {
                FragileCrystal crystal = (FragileCrystal) oud;
                deferredActions.add(() -> onBoulderHitCrystal(boulder, crystal));
            } else if (oud instanceof TargetButton && boulder.parried) {
                TargetButton btn = (TargetButton) oud;
                deferredActions.add(() -> onParriedBoulderHitTarget(boulder, btn));
            } else if (oud instanceof ArcherEnemy && boulder.parried) {
                ArcherEnemy archer = (ArcherEnemy) oud;
                deferredActions.add(() -> onParriedBoulderHitArcher(boulder, archer));
            } else if (oud instanceof RamEnemy && boulder.parried) {
                RamEnemy ram = (RamEnemy) oud;
                deferredActions.add(() -> onParriedBoulderHitRam(boulder, ram));
            } else if (oud instanceof BossEnemy && boulder.parried) {
                BossEnemy b = (BossEnemy) oud;
                deferredActions.add(() -> onParriedBoulderHitBoss(boulder, b));
            } else if (oud instanceof Door && !((Door) oud).open) {
                deferredActions.add(() -> shatterBoulder(boulder));
            }
        }
    }

    private void handleContactEnd(Fixture self, Fixture other) {
        Object ud = self.getUserData();
        Object oud = other.getUserData();
        if ("player_foot".equals(ud) && !other.isSensor()) {
            if ("wood_oneway".equals(oud)) {
                player.woodContacts = Math.max(0, player.woodContacts - 1);
            } else {
                player.groundContacts = Math.max(0, player.groundContacts - 1);
                if (oud instanceof MovingPlatform && player.standingPlatform == oud) {
                    player.standingPlatform = null;
                }
            }
        } else if ("player_wall_left".equals(ud) && !other.isSensor() && !"wood_oneway".equals(oud)) {
            player.leftWallContacts = Math.max(0, player.leftWallContacts - 1);
        } else if ("player_wall_right".equals(ud) && !other.isSensor() && !"wood_oneway".equals(oud)) {
            player.rightWallContacts = Math.max(0, player.rightWallContacts - 1);
        }
    }

    // -------------------------------------------------------------------------
    // Shield Bounce / Pogo Interactions (Location 2 Core Ability!)
    // -------------------------------------------------------------------------
    private void onPlayerPogoSpike() {
        if (!player.alive || player.reachedExit) return;
        if (player.pogoGraceTimer > 0.08f) return;
        player.applyPogoBounce(GameConfig.POGO_BOUNCE_VEL);
        screenShake = Math.max(screenShake, 2.0f);
        particles.spawnPogoEffect(player.getX(), player.getY() - GameConfig.PLAYER_HEIGHT * 0.5f);
        assets.play(assets.sfxPogo, 0.85f, 1.0f);
    }

    private void onPlayerPogoBoulder(RollingBoulder boulder) {
        if (!player.alive || player.reachedExit || boulder.markedForRemoval) return;
        if (player.pogoGraceTimer > 0.08f) return;
        player.applyPogoBounce(GameConfig.POGO_BOULDER_BOUNCE_VEL);
        screenShake = Math.max(screenShake, 2.5f);
        particles.spawnPogoEffect(player.getX(), player.getY() - GameConfig.PLAYER_HEIGHT * 0.5f);
        assets.play(assets.sfxPogo, 0.9f, 1.08f);
    }

    private void onPlayerPogoRam(RamEnemy ram) {
        if (!player.alive || player.reachedExit || !ram.alive) return;
        if (player.pogoGraceTimer > 0.08f) return;
        player.applyPogoBounce(GameConfig.POGO_BOUNCE_VEL);
        ram.stun(GameConfig.RAM_STUN_POGO, 0f);
        screenShake = Math.max(screenShake, 2.6f);
        particles.spawnPogoEffect(ram.getX(), ram.getY() + 0.45f);
        assets.play(assets.sfxPogo, 0.9f, 1.04f);
        assets.play(assets.sfxRamStun, 0.6f, 1.1f);
    }

    private void onPlayerPogoArcher(ArcherEnemy archer) {
        if (!player.alive || player.reachedExit || !archer.alive) return;
        if (player.pogoGraceTimer > 0.08f) return;
        player.applyPogoBounce(GameConfig.POGO_BOUNCE_VEL);
        screenShake = Math.max(screenShake, 2.2f);
        particles.spawnPogoEffect(archer.getX(), archer.getY() + 0.55f);
        assets.play(assets.sfxPogo, 0.88f, 1.08f);
    }

    // -------------------------------------------------------------------------
    // Combat & Shield Interactions (100% Defense-Based!)
    // -------------------------------------------------------------------------
    private void onArrowHitPlayer(ArrowProjectile arrow) {
        if (!player.alive || player.reachedExit || arrow.markedForRemoval || arrow.parried) return;

        if (player.isShieldCovering(arrow)) {
            Vector2 av = arrow.body.getLinearVelocity();
            float hitX = player.getX() + (player.shield.aim == ShieldController.AimDir.UP ? 0f : player.facing * 0.45f);
            float hitY = player.getY() + (player.shield.aim == ShieldController.AimDir.UP ? 0.55f : 0.05f);

            if (player.shield.isParrying()) {
                float newVx, newVy;
                if (player.shield.aim == ShieldController.AimDir.UP) {
                    if (boss != null && !boss.defeated && boss.getY() > hitY + 0.5f) {
                        float dx = boss.getX() - hitX;
                        float dy = boss.getY() - hitY;
                        float dist = Math.max(0.1f, (float) Math.hypot(dx, dy));
                        newVx = (dx / dist) * GameConfig.ARROW_SPEED_PARRIED;
                        newVy = (dy / dist) * GameConfig.ARROW_SPEED_PARRIED;
                    } else {
                        newVx = 0f;
                        newVy = GameConfig.ARROW_SPEED_PARRIED;
                    }
                } else if (boss != null && !boss.defeated && Math.abs(av.y) > 0.6f) {
                    // Reflect Boss's aimed Sun-Bolts straight back toward the hovering Boss!
                    float dx = boss.getX() - hitX;
                    float dy = boss.getY() - hitY;
                    float dist = Math.max(0.1f, (float) Math.hypot(dx, dy));
                    newVx = (dx / dist) * GameConfig.ARROW_SPEED_PARRIED;
                    newVy = (dy / dist) * GameConfig.ARROW_SPEED_PARRIED;
                } else {
                    float dirX = av.x != 0 ? -Math.signum(av.x) : player.facing;
                    newVx = dirX * GameConfig.ARROW_SPEED_PARRIED;
                    newVy = 0f;
                }
                arrow.reflect(newVx, newVy);
                player.shield.onParrySuccess();
                totalParries++;
                hitstopTimer = GameConfig.PARRY_HITSTOP;
                screenShake = Math.max(screenShake, 3.8f);
                particles.spawnParryEffect(hitX, hitY);
                assets.play(assets.sfxParry, 0.9f, 1.0f);
            } else {
                float pushDir = av.x != 0 ? Math.signum(av.x) : -player.facing;
                player.applyBlockKnockback(pushDir);
                destroyArrow(arrow, false);
                screenShake = Math.max(screenShake, 1.8f);
                particles.spawnBlockEffect(hitX, hitY);
                assets.play(assets.sfxBlock, 0.85f, 1.0f);
            }
        } else {
            destroyArrow(arrow, false);
            killPlayer();
        }
    }

    private void onParriedArrowHitPrism(ArrowProjectile arrow, SunPrism prism) {
        if (prism.deflectArrow(arrow)) {
            screenShake = Math.max(screenShake, 1.8f);
            particles.spawnParryEffect(prism.gx + 0.5f, prism.gy + 0.5f);
            assets.play(assets.sfxPrism, 0.82f, 1.0f);
        }
    }

    public void onCrumbleBreak() {
        screenShake = Math.max(screenShake, 1.6f);
        assets.play(assets.sfxCrumble, 0.72f, 1.0f);
    }

    public void onPlayerGlideStart() {
        assets.play(assets.sfxGlide, 0.48f, 1.0f);
    }

    public void onWindRingBoost() {
        screenShake = Math.max(screenShake, 1.8f);
        assets.play(assets.sfxWindWhoosh, 0.75f, 1.1f);
    }

    private void onPlayerPogoBoss(BossEnemy b) {
        if (!player.alive || player.reachedExit || b.defeated) return;
        if (player.pogoGraceTimer > 0.08f) return;
        player.applyPogoBounce(GameConfig.POGO_BOULDER_BOUNCE_VEL);
        screenShake = Math.max(screenShake, 3.2f);
        particles.spawnPogoEffect(b.getX(), b.getY() + 0.9f);
        assets.play(assets.sfxPogo, 0.9f, 1.08f);
        b.takeHit(this);
    }

    private void onPlayerTouchBoss(BossEnemy b) {
        if (!player.alive || player.reachedExit || b.defeated) return;
        if (player.pogoGraceTimer > 0f) return;
        if (player.isPogoReady(pogoUnlocked) && player.getY() >= b.getY() + 0.35f) {
            onPlayerPogoBoss(b);
            return;
        }
        float dx = b.getX() - player.getX();
        float pushDir = dx >= 0 ? -1f : 1f;
        if (player.isShieldFacingX(b.getX())) {
            if (player.shield.isParrying()) {
                player.shield.onParrySuccess();
                totalParries++;
                player.applyBlockKnockback(pushDir * 0.6f);
                b.takeHit(this);
            } else {
                player.applyBlockKnockback(pushDir * 1.1f);
                particles.spawnBlockEffect((player.getX() + b.getX()) * 0.5f, player.getY());
                assets.play(assets.sfxBlock, 0.9f, 0.9f);
            }
        } else if (b.isStunned()) {
            player.applyBlockKnockback(pushDir * 0.5f);
        } else {
            killPlayer();
        }
    }

    private void onParriedArrowHitBoss(ArrowProjectile arrow, BossEnemy b) {
        if (arrow.markedForRemoval || b.defeated) return;
        destroyArrow(arrow, false);
        b.takeHit(this);
    }

    private void onParriedBoulderHitBoss(RollingBoulder boulder, BossEnemy b) {
        if (boulder.markedForRemoval || b.defeated) return;
        shatterBoulder(boulder);
        b.takeHit(this);
    }

    public void onBossDamaged(float x, float y) {
        hitstopTimer = 0.075f;
        screenShake = Math.max(screenShake, 4.8f);
        assets.play(assets.sfxBossHit, 0.95f, 1.0f);
    }

    public void onBossRoar(float x, float y) {
        screenShake = Math.max(screenShake, 2.8f);
        assets.play(assets.sfxBossRoar, 0.72f, 1.0f);
    }

    public void onBossDefeated(float x, float y) {
        hitstopTimer = 0.14f;
        screenShake = 6.5f;
        particles.spawnParryEffect(x, y);
        particles.spawnBurst(x, y, 36, new Color(1f, 0.92f, 0.42f, 1f), 3f, 13f, 0.65f, 3.5f, -10f);
        assets.play(assets.sfxBossRoar, 0.9f, 0.85f);
        assets.play(assets.sfxLevelClear, 0.95f, 1.0f);
        for (Door d : doors) {
            d.setOpen(true);
            particles.spawnDust(d.gx + 0.5f, d.gy + 0.5f, 8);
        }
    }

    public void onWindGust(float x, float y) {
        assets.play(assets.sfxWindWhoosh, 0.42f, 1.0f);
    }

    private void onBoulderHitPlayer(RollingBoulder boulder) {
        if (!player.alive || player.reachedExit || boulder.markedForRemoval || boulder.parried) return;
        if (player.pogoGraceTimer > 0f) return;

        // Approaching from above while Pogo-ready -> springboard bounce!
        if (player.isPogoReady(pogoUnlocked) && player.getY() >= boulder.getY() + 0.15f) {
            onPlayerPogoBoulder(boulder);
            return;
        }

        // Front Shield Block or Parry against incoming boulder!
        if (player.isShieldFacingX(boulder.getX())) {
            float hitX = (player.getX() + boulder.getX()) * 0.5f;
            float hitY = boulder.getY();
            if (player.shield.isParrying()) {
                int newDir = boulder.dir != 0 ? -boulder.dir : player.facing;
                boulder.reflectBack(newDir);
                player.shield.onParrySuccess();
                totalParries++;
                hitstopTimer = GameConfig.PARRY_HITSTOP;
                screenShake = Math.max(screenShake, 4.0f);
                particles.spawnParryEffect(hitX, hitY);
                assets.play(assets.sfxParry, 0.9f, 0.95f);
                assets.play(assets.sfxBoulderHit, 0.7f, 1.05f);
            } else {
                player.applyBlockKnockback(boulder.dir != 0 ? boulder.dir : -player.facing);
                shatterBoulder(boulder);
                particles.spawnBlockEffect(hitX, hitY);
                assets.play(assets.sfxBlock, 0.85f, 0.9f);
            }
        } else {
            shatterBoulder(boulder);
            killPlayer();
        }
    }

    private void onPlayerTouchRam(RamEnemy ram) {
        if (!player.alive || player.reachedExit || !ram.alive) return;
        if (player.pogoGraceTimer > 0f) return;

        // Landing from above with Pogo-ready shield -> bounce & stun!
        if (player.isPogoReady(pogoUnlocked) && player.getY() >= ram.getY() + 0.25f) {
            onPlayerPogoRam(ram);
            return;
        }

        float dx = ram.getX() - player.getX();
        float pushPlayerDir = dx >= 0 ? -1f : 1f;

        if (player.isShieldFacingX(ram.getX())) {
            float hitX = (player.getX() + ram.getX()) * 0.5f;
            float hitY = player.getY();
            if (player.shield.isParrying()) {
                ram.stun(GameConfig.RAM_STUN_PARRY, -pushPlayerDir * 6.2f);
                player.applyBlockKnockback(pushPlayerDir * 0.5f);
                player.shield.onParrySuccess();
                totalParries++;
                hitstopTimer = GameConfig.PARRY_HITSTOP;
                screenShake = Math.max(screenShake, 4.0f);
                particles.spawnParryEffect(hitX, hitY);
                assets.play(assets.sfxParry, 0.9f, 0.95f);
                assets.play(assets.sfxRamStun, 0.85f, 1.0f);
            } else {
                ram.stun(GameConfig.RAM_STUN_BLOCK, -pushPlayerDir * 3.5f);
                player.applyBlockKnockback(pushPlayerDir);
                screenShake = Math.max(screenShake, 2.4f);
                particles.spawnBlockEffect(hitX, hitY);
                assets.play(assets.sfxBlock, 0.85f, 0.95f);
                assets.play(assets.sfxRamStun, 0.7f, 0.95f);
            }
        } else if (ram.isStunned()) {
            // Stunned ram is safe to brush past (gently nudges hero back)
            player.applyBlockKnockback(pushPlayerDir * 0.4f);
        } else {
            killPlayer();
        }
    }

    private void onPlayerTouchArcher(ArcherEnemy archer) {
        if (!player.alive || player.reachedExit || !archer.alive) return;
        if (player.pogoGraceTimer > 0f) return;
        if (player.isPogoReady(pogoUnlocked) && player.getY() >= archer.getY() + 0.25f) {
            onPlayerPogoArcher(archer);
            return;
        }
        float dx = archer.getX() - player.getX();
        boolean facingArcher = (dx * player.facing >= -0.1f);
        if (player.shield.isActive() && facingArcher) {
            player.applyBlockKnockback(dx >= 0 ? -1f : 1f);
            particles.spawnBlockEffect(player.getX() + player.facing * 0.4f, player.getY());
            assets.play(assets.sfxBlock, 0.7f, 1.05f);
        } else {
            killPlayer();
        }
    }

    private void onArrowHitCrystal(ArrowProjectile arrow, FragileCrystal crystal) {
        if (arrow.markedForRemoval || crystal.shattered) return;
        if (arrow.parried) {
            destroyArrow(arrow, false);
            shatterCrystalCluster(crystal);
            screenShake = Math.max(screenShake, 3.0f);
            assets.play(assets.sfxCrystalBreak, 0.85f, 1.0f);
        } else {
            destroyArrow(arrow, true);
        }
    }

    private void onBoulderHitCrystal(RollingBoulder boulder, FragileCrystal crystal) {
        if (boulder.markedForRemoval || crystal.shattered) return;
        if (boulder.parried) {
            shatterCrystalCluster(crystal);
            shatterBoulder(boulder);
            screenShake = Math.max(screenShake, 3.5f);
            assets.play(assets.sfxCrystalBreak, 0.85f, 1.0f);
        } else {
            shatterBoulder(boulder);
        }
    }

    private void onParriedBoulderHitTarget(RollingBoulder boulder, TargetButton btn) {
        if (boulder.markedForRemoval) return;
        shatterBoulder(boulder);
        activateTarget(btn);
    }

    private void onParriedBoulderHitArcher(RollingBoulder boulder, ArcherEnemy archer) {
        if (boulder.markedForRemoval || !archer.alive) return;
        archer.alive = false;
        archer.markedForRemoval = true;
        shatterBoulder(boulder);
        hitstopTimer = 0.045f;
        screenShake = Math.max(screenShake, 3.4f);
        particles.spawnBurst(archer.getX(), archer.getY(), 16, new Color(0.45f, 0.72f, 0.28f, 1f), 2.5f, 8f, 0.35f, 3f, -18f);
        assets.play(assets.sfxEnemyHit, 0.85f, 1.0f);
    }

    private void onParriedBoulderHitRam(RollingBoulder boulder, RamEnemy ram) {
        if (boulder.markedForRemoval || !ram.alive) return;
        ram.alive = false;
        ram.markedForRemoval = true;
        shatterBoulder(boulder);
        hitstopTimer = 0.05f;
        screenShake = Math.max(screenShake, 3.8f);
        particles.spawnBurst(ram.getX(), ram.getY(), 18, new Color(0.75f, 0.42f, 0.24f, 1f), 2.5f, 9f, 0.38f, 3f, -18f);
        assets.play(assets.sfxEnemyHit, 0.9f, 0.9f);
    }

    private void shatterCrystalCluster(FragileCrystal start) {
        Array<FragileCrystal> queue = new Array<>();
        queue.add(start);
        start.shattered = true;
        start.markedForRemoval = true;

        for (int i = 0; i < queue.size; i++) {
            FragileCrystal cur = queue.get(i);
            particles.spawnCrystalShatter(cur.gx + 0.5f, cur.gy + 0.5f);
            for (FragileCrystal other : crystals) {
                if (other.shattered) continue;
                int dist = Math.abs(other.gx - cur.gx) + Math.abs(other.gy - cur.gy);
                if (dist == 1) {
                    other.shattered = true;
                    other.markedForRemoval = true;
                    queue.add(other);
                }
            }
        }
    }

    private void onParriedArrowHitArcher(ArrowProjectile arrow, ArcherEnemy archer) {
        if (arrow.markedForRemoval || !archer.alive) return;
        archer.alive = false;
        archer.markedForRemoval = true;
        destroyArrow(arrow, false);
        hitstopTimer = 0.045f;
        screenShake = Math.max(screenShake, 3.0f);
        particles.spawnBurst(archer.getX(), archer.getY(), 16, new Color(0.45f, 0.72f, 0.28f, 1f), 2.5f, 8f, 0.35f, 3f, -18f);
        assets.play(assets.sfxEnemyHit, 0.85f, 1.0f);
    }

    private void onParriedArrowHitRam(ArrowProjectile arrow, RamEnemy ram) {
        if (arrow.markedForRemoval || !ram.alive) return;
        ram.alive = false;
        ram.markedForRemoval = true;
        destroyArrow(arrow, false);
        hitstopTimer = 0.045f;
        screenShake = Math.max(screenShake, 3.4f);
        particles.spawnBurst(ram.getX(), ram.getY(), 18, new Color(0.75f, 0.42f, 0.24f, 1f), 2.5f, 9f, 0.36f, 3f, -18f);
        assets.play(assets.sfxEnemyHit, 0.9f, 0.92f);
    }

    private void onParriedArrowHitTarget(ArrowProjectile arrow, TargetButton btn) {
        if (arrow.markedForRemoval) return;
        destroyArrow(arrow, false);
        activateTarget(btn);
    }

    private void activateTarget(TargetButton btn) {
        if (!btn.activated) {
            btn.activated = true;
            particles.spawnBurst(btn.gx + 0.5f, btn.gy + 0.5f, 14, new Color(0.45f, 0.95f, 0.42f, 1f), 2f, 7f, 0.32f, 2.5f, -8f);
            assets.play(assets.sfxButtonHit, 0.85f, 1.0f);
            checkAllTargets();
        }
    }

    private void checkAllTargets() {
        for (TargetButton tb : targets) {
            if (!tb.activated) return;
        }
        for (Door d : doors) {
            d.setOpen(true);
            particles.spawnDust(d.gx + 0.5f, d.gy + 0.5f, 6);
        }
        if (doors.size > 0) {
            assets.play(assets.sfxDoorOpen, 0.85f, 1.0f);
        }
        screenShake = Math.max(screenShake, 2.0f);
    }

    public void spawnEnemyArrow(float x, float y, float vx, float vy) {
        arrows.add(new ArrowProjectile(box2d, x, y, vx, vy));
        assets.play(assets.sfxArrowShoot, 0.55f, 1.0f);
    }

    public void spawnBoulder(BoulderSpawner spawner) {
        float sx = spawner.gx + 0.5f + spawner.dir * 0.4f;
        float sy = spawner.gy + 0.56f;
        boulders.add(new RollingBoulder(box2d, spawner, sx, sy, spawner.dir));
        spawner.activeCount++;
        particles.spawnDust(sx, sy, 5);
        assets.play(assets.sfxBoulderHit, 0.42f, 0.92f);
    }

    private void shatterBoulder(RollingBoulder boulder) {
        if (boulder.markedForRemoval) return;
        boulder.markedForRemoval = true;
        particles.spawnStoneShatter(boulder.getX(), boulder.getY());
        assets.play(assets.sfxBoulderHit, 0.65f, 1.05f);
    }

    private void destroyArrow(ArrowProjectile arrow, boolean dust) {
        if (arrow.markedForRemoval) return;
        arrow.markedForRemoval = true;
        if (dust) {
            particles.spawnDust(arrow.getX(), arrow.getY(), 4);
        }
    }

    public void onPlayerJump(float x, float y, boolean wallJump) {
        particles.spawnDust(x, y, wallJump ? 6 : 5);
        assets.play(wallJump ? assets.sfxWallJump : assets.sfxJump, 0.65f, 1.0f);
    }

    public void onPlayerLanded(float x, float y) {
        particles.spawnDust(x, y, 4);
        assets.play(assets.sfxLand, 0.45f, 1.0f);
    }

    public void onPlayerGeyserLift(float x, float y) {
        particles.spawnGeyserSplash(x, y, 5);
        assets.play(assets.sfxGeyser, 0.55f, 1.0f);
    }

    public void killPlayer() {
        if (!player.alive || player.reachedExit) return;
        player.alive = false;
        totalDeaths++;
        respawnTimer = GameConfig.RESPAWN_DELAY;
        screenShake = 4.5f;
        particles.spawnDeathBurst(player.getX(), player.getY());
        assets.play(assets.sfxDeath, 0.8f, 1.0f);
        player.body.setLinearVelocity(0f, 0f);
        player.body.setGravityScale(0f);
    }

    private void reachExit() {
        if (!player.alive || player.reachedExit) return;
        player.reachedExit = true;
        levelClearTimer = GameConfig.LEVEL_CLEAR_DELAY;
        player.body.setLinearVelocity(0f, 0f);
        particles.spawnParryEffect(exitX, exitY);
        assets.play(assets.sfxLevelClear, 0.85f, 1.0f);
    }

    // -------------------------------------------------------------------------
    // Main Simulation Tick
    // -------------------------------------------------------------------------
    public void update(float dt, InputState input) {
        worldTime += dt;
        if (screenShake > 0f) screenShake = Math.max(0f, screenShake - 18f * dt);
        particles.update(dt);

        if (hitstopTimer > 0f) {
            hitstopTimer = Math.max(0f, hitstopTimer - dt);
            return;
        }

        if (respawnTimer > 0f) {
            respawnTimer -= dt;
            if (respawnTimer <= 0f) {
                loadLevel(level);
            }
            return;
        }

        if (levelClearTimer > 0f) {
            levelClearTimer -= dt;
            if (levelClearTimer <= 0f) {
                levelCompleted = true;
            }
            return;
        }

        // Fixed-timestep Box2D update
        physicsAccumulator += Math.min(dt, 0.05f);
        while (physicsAccumulator >= GameConfig.FIXED_STEP) {
            for (MovingPlatform mp : movingPlatforms) {
                mp.update(GameConfig.FIXED_STEP);
            }
            for (CrumblePlatform cp : crumblePlatforms) {
                cp.update(GameConfig.FIXED_STEP, this);
            }
            player.update(GameConfig.FIXED_STEP, input, this);
            for (WaterGeyser g : geysers) {
                g.update(GameConfig.FIXED_STEP, this);
            }
            for (WindRing wr : windRings) {
                wr.update(GameConfig.FIXED_STEP, input, this);
            }
            for (SunPrism sp : prisms) {
                sp.update(GameConfig.FIXED_STEP);
            }
            if (boss != null) {
                boss.update(GameConfig.FIXED_STEP, this);
            }
            for (ArcherEnemy a : archers) {
                a.update(GameConfig.FIXED_STEP, this);
            }
            for (BoulderSpawner sp : boulderSpawners) {
                sp.update(GameConfig.FIXED_STEP, this);
            }
            for (RollingBoulder b : boulders) {
                b.update(GameConfig.FIXED_STEP);
            }
            for (RamEnemy r : rams) {
                r.update(GameConfig.FIXED_STEP, this);
            }
            for (ArrowProjectile arr : arrows) {
                arr.lifeTimer -= GameConfig.FIXED_STEP;
                if (arr.lifeTimer <= 0f) arr.markedForRemoval = true;
            }

            box2d.step(GameConfig.FIXED_STEP, 6, 2);
            flushDeferredActions();
            cleanupMarkedEntities();

            if (player.alive && player.getY() < -1.8f) {
                killPlayer();
            }

            physicsAccumulator -= GameConfig.FIXED_STEP;
            input.consumePhysicsEdges();
        }
    }

    private void flushDeferredActions() {
        if (deferredActions.size == 0) return;
        for (int i = 0; i < deferredActions.size; i++) {
            deferredActions.get(i).run();
        }
        deferredActions.clear();
    }

    private void cleanupMarkedEntities() {
        for (int i = arrows.size - 1; i >= 0; i--) {
            ArrowProjectile a = arrows.get(i);
            if (a.markedForRemoval) {
                box2d.destroyBody(a.body);
                arrows.removeIndex(i);
            }
        }
        for (int i = boulders.size - 1; i >= 0; i--) {
            RollingBoulder b = boulders.get(i);
            if (b.markedForRemoval) {
                if (b.owner != null) b.owner.activeCount = Math.max(0, b.owner.activeCount - 1);
                box2d.destroyBody(b.body);
                boulders.removeIndex(i);
            }
        }
        for (int i = archers.size - 1; i >= 0; i--) {
            ArcherEnemy e = archers.get(i);
            if (e.markedForRemoval) {
                box2d.destroyBody(e.body);
                archers.removeIndex(i);
            }
        }
        for (int i = rams.size - 1; i >= 0; i--) {
            RamEnemy r = rams.get(i);
            if (r.markedForRemoval) {
                box2d.destroyBody(r.body);
                rams.removeIndex(i);
            }
        }
        for (int i = crystals.size - 1; i >= 0; i--) {
            FragileCrystal c = crystals.get(i);
            if (c.markedForRemoval) {
                box2d.destroyBody(c.body);
                crystals.removeIndex(i);
            }
        }
    }

    private void disposeWorld() {
        if (box2d != null) {
            box2d.dispose();
            box2d = null;
        }
    }

    @Override
    public void dispose() {
        disposeWorld();
    }
}
