package com.enterprise.common.redis.constant;

/**
 * Redis Cache Constants
 * Define cache names and key patterns for consistent usage
 * 
 * @author Enterprise AI Team
 */
public final class CacheConstants {

    private CacheConstants() {
        // Prevent instantiation
    }

    // ==================== Cache Names (for @Cacheable) ====================
    
    /** User cache - 1 hour TTL */
    public static final String CACHE_USER = "user";
    
    /** User profile cache - 2 hours TTL */
    public static final String CACHE_USER_PROFILE = "user:profile";
    
    /** User permissions cache - 30 minutes TTL */
    public static final String CACHE_USER_PERMISSIONS = "user:permissions";
    
    /** Token cache - 24 hours TTL */
    public static final String CACHE_TOKEN = "token";
    
    /** Token blacklist cache - 7 days TTL */
    public static final String CACHE_TOKEN_BLACKLIST = "token:blacklist";
    
    /** QA answer cache - 10 minutes TTL */
    public static final String CACHE_QA = "qa:cache";
    
    /** QA history cache - 5 minutes TTL */
    public static final String CACHE_QA_HISTORY = "qa:history";
    
    /** QA hot questions cache - 15 minutes TTL */
    public static final String CACHE_QA_HOT = "qa:hot";
    
    /** Document cache - 30 minutes TTL */
    public static final String CACHE_DOCUMENT = "document";
    
    /** Document list cache - 5 minutes TTL */
    public static final String CACHE_DOCUMENT_LIST = "document:list";
    
    /** Document stats cache - 10 minutes TTL */
    public static final String CACHE_DOCUMENT_STATS = "document:stats";
    
    /** Task cache - 15 minutes TTL */
    public static final String CACHE_TASK = "task";
    
    /** Task list cache - 5 minutes TTL */
    public static final String CACHE_TASK_LIST = "task:list";
    
    /** Task stats cache - 10 minutes TTL */
    public static final String CACHE_TASK_STATS = "task:stats";
    
    /** Hot data cache - 5 minutes TTL */
    public static final String CACHE_HOTDATA = "hotdata";
    
    /** Hot ranking cache - 1 minute TTL */
    public static final String CACHE_HOTDATA_RANKING = "hotdata:ranking";
    
    /** Config cache - 6 hours TTL */
    public static final String CACHE_CONFIG = "config";
    
    /** Dictionary cache - 12 hours TTL */
    public static final String CACHE_DICTIONARY = "dictionary";

    // ==================== Key Prefixes (for manual Redis operations) ====================
    
    /** User key prefix */
    public static final String KEY_USER = "enterprise:user:";
    
    /** Token key prefix */
    public static final String KEY_TOKEN = "enterprise:token:";
    
    /** Session key prefix */
    public static final String KEY_SESSION = "enterprise:session:";
    
    /** Lock key prefix */
    public static final String KEY_LOCK = "enterprise:lock:";
    
    /** Rate limit key prefix */
    public static final String KEY_RATE_LIMIT = "enterprise:ratelimit:";
    
    /** Counter key prefix */
    public static final String KEY_COUNTER = "enterprise:counter:";
    
    /** Hot data key prefix */
    public static final String KEY_HOT = "enterprise:hot:";
    
    /** Ranking key prefix */
    public static final String KEY_RANKING = "enterprise:ranking:";

    // ==================== TTL Constants (in seconds) ====================
    
    /** 1 minute */
    public static final long TTL_ONE_MINUTE = 60;
    
    /** 5 minutes */
    public static final long TTL_FIVE_MINUTES = 300;
    
    /** 10 minutes */
    public static final long TTL_TEN_MINUTES = 600;
    
    /** 30 minutes */
    public static final long TTL_THIRTY_MINUTES = 1800;
    
    /** 1 hour */
    public static final long TTL_ONE_HOUR = 3600;
    
    /** 6 hours */
    public static final long TTL_SIX_HOURS = 21600;
    
    /** 12 hours */
    public static final long TTL_TWELVE_HOURS = 43200;
    
    /** 24 hours */
    public static final long TTL_ONE_DAY = 86400;
    
    /** 7 days */
    public static final long TTL_ONE_WEEK = 604800;
}
