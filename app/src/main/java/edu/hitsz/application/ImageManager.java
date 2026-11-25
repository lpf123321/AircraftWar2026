package edu.hitsz.application;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;

import java.util.HashMap;
import java.util.Map;

import edu.hitsz.R;
import edu.hitsz.aircraft.AceEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.item.BombItem;
import edu.hitsz.item.FireItem;
import edu.hitsz.item.FreezeItem;
import edu.hitsz.item.HpItem;
import edu.hitsz.item.SuperFireItem;

/**
 * 综合管理图片的加载与访问。
 *
 * <p>Android 版把 Windows 版的 {@code ImageIO.read(new FileInputStream(...))}
 * 改为 {@link BitmapFactory#decodeResource(Resources, int, BitmapFactory.Options)}，
 * 图片统一放在 {@code res/drawable} 下，通过资源 ID 加载。</p>
 *
 * <p>使用前必须在游戏界面创建时调用一次 {@link #init(Context)} 或
 * {@link #init(Resources)}；图片只解码一次并缓存，绘制循环中不再重复加载。</p>
 *
 * @author hitsz
 */
public final class ImageManager {

    private static final String TAG = "ImageManager";

    /**
     * 类名-图片 映射，存储各基类的图片。<br>
     * 可使用 {@code CLASSNAME_IMAGE_MAP.get(obj.getClass().getName())} 获得对象对应的图片。
     */
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_IMAGE_NORMAL;
    public static Bitmap BACKGROUND_IMAGE_HARD;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ACE_ENEMY_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap HP_ITEM_IMAGE;
    public static Bitmap FIRE_ITEM_IMAGE;
    public static Bitmap SUPER_FIRE_ITEM_IMAGE;
    public static Bitmap BOMB_ITEM_IMAGE;
    public static Bitmap FREEZE_ITEM_IMAGE;

    private static volatile boolean initialized;

    private ImageManager() {
    }

    /**
     * 使用 Context 初始化图片资源。
     * 内部取 ApplicationContext，避免静态类长期持有 Activity 造成内存泄漏。
     */
    public static synchronized void init(Context context) {
        if (initialized) {
            return;
        }
        Context applicationContext = context.getApplicationContext();
        Context safeContext = applicationContext != null ? applicationContext : context;
        init(safeContext.getResources());
    }

    /**
     * 使用 Resources 初始化图片资源。
     */
    public static synchronized void init(Resources resources) {
        if (initialized) {
            return;
        }

        // 游戏图片按原始像素加载，不随设备密度缩放
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inScaled = false;

        BACKGROUND_IMAGE = decode(resources, R.drawable.bg, options);
        BACKGROUND_IMAGE_NORMAL = decode(resources, R.drawable.bg2, options);
        BACKGROUND_IMAGE_HARD = decode(resources, R.drawable.bg3, options);

        HERO_IMAGE = decode(resources, R.drawable.hero, options);
        MOB_ENEMY_IMAGE = decode(resources, R.drawable.mob, options);
        ELITE_ENEMY_IMAGE = decode(resources, R.drawable.elite, options);
        ELITE_PLUS_ENEMY_IMAGE = decode(resources, R.drawable.eliteplus, options);
        ACE_ENEMY_IMAGE = decode(resources, R.drawable.elitepro, options);
        BOSS_ENEMY_IMAGE = decode(resources, R.drawable.boss, options);
        HP_ITEM_IMAGE = decode(resources, R.drawable.prop_blood, options);
        FIRE_ITEM_IMAGE = decode(resources, R.drawable.prop_bullet, options);
        SUPER_FIRE_ITEM_IMAGE = decode(resources, R.drawable.prop_bulletplus, options);
        BOMB_ITEM_IMAGE = decode(resources, R.drawable.prop_bomb, options);
        FREEZE_ITEM_IMAGE = decode(resources, R.drawable.prop_freeze, options);
        HERO_BULLET_IMAGE = decode(resources, R.drawable.bullet_hero, options);
        ENEMY_BULLET_IMAGE = decode(resources, R.drawable.bullet_enemy, options);

        CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
        CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(), ELITE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(ElitePlusEnemy.class.getName(), ELITE_PLUS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(AceEnemy.class.getName(), ACE_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HpItem.class.getName(), HP_ITEM_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FireItem.class.getName(), FIRE_ITEM_IMAGE);
        CLASSNAME_IMAGE_MAP.put(SuperFireItem.class.getName(), SUPER_FIRE_ITEM_IMAGE);
        CLASSNAME_IMAGE_MAP.put(BombItem.class.getName(), BOMB_ITEM_IMAGE);
        CLASSNAME_IMAGE_MAP.put(FreezeItem.class.getName(), FREEZE_ITEM_IMAGE);
        CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
        CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);

        initialized = true;
    }

    /**
     * 通过类名获得图片。
     */
    public static Bitmap get(String className) {
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    /**
     * 通过对象获得其运行类型对应的图片。
     */
    public static Bitmap get(Object obj) {
        if (obj == null) {
            return null;
        }
        return get(obj.getClass().getName());
    }

    private static Bitmap decode(Resources resources, int resId, BitmapFactory.Options options) {
        Bitmap bitmap = BitmapFactory.decodeResource(resources, resId, options);
        if (bitmap == null) {
            Log.e(TAG, "图片加载失败, resId=" + resId);
        }
        return bitmap;
    }
}
