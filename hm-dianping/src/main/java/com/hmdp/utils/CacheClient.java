package com.hmdp.utils;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.hmdp.entity.Shop;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static com.hmdp.utils.RedisConstants.*;

@Slf4j
@Component

public class CacheClient {
    private final StringRedisTemplate stringRedisTemplate;

    public CacheClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public void set(String key, Object value, Long time, TimeUnit timeUnit) {
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value),time,timeUnit);
    }

    public void setWithLogicalExpire(String key,Object value,Long time,TimeUnit timeUnit){
        //添加逻辑过期时间
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(timeUnit.toSeconds(time)));
        //存入redis
        stringRedisTemplate.opsForValue().set(key,JSONUtil.toJsonStr(redisData));
    }

    public <R,ID> R queryWithPassThrough(
            String keyPrefix , ID id , Class<R> type, Function<ID,R> dbFallback,Long time,TimeUnit timeUnit){
        //1.从redis查询缓存
        String key = keyPrefix+id;
        String json = stringRedisTemplate.opsForValue().get(key);
        //2.判断商铺是否在缓存中存在
        if (StrUtil.isNotBlank(json)) {
            //3.如果存在直接返回
            R r = JSONUtil.toBean(json, type);
            return r;
        }
        //判断命中的缓存是否是“”
        if(json != null){
            return null;
        }
        //4.不存在根据id查询数据库
        R r = dbFallback.apply(id);
        //5.不存在返回错误
        if(r == null){
            //将空值写入Redis，防止缓存击穿
            stringRedisTemplate.opsForValue().set(key,"",CACHE_NULL_TTL,TimeUnit.MINUTES);
            return null;
        }
        //6.存在将数据写入Redis
        this.set(key,r,time,timeUnit);
        return r;
    }

    private static final ExecutorService CACHE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    public <R,ID> R queryWithLogicalExpire(
            String keyPrefix,ID id,Class<R> type,Function<ID,R> dbFallback,Long time,TimeUnit timeUnit){
        //1.从redis查询商铺缓存
        String key = keyPrefix+id;
        String json = stringRedisTemplate.opsForValue().get(key);
        //2.判断缓存是否命中，未命中直接返回null
        if (StrUtil.isBlank(json)) {
            return null;
        }
        //4.命中之后取出商铺，以及它的逻辑过期时间以判断是否过期
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
        JSONObject data =(JSONObject) redisData.getData();
        R r = JSONUtil.toBean(data, type);
        LocalDateTime expireTime = redisData.getExpireTime();
        //5.判断是否过期
        if (expireTime.isAfter(LocalDateTime.now())) {
            //5.1.未过期直接返回
            return r;
        }
        //5.2 过期缓存重建
        //6. 缓存重建
        //6.1 访问互斥锁
        String lockKey = LOCK_SHOP_KEY + id;
        Boolean isLock = trylock(lockKey);
        //判断是否拿到锁
        if(isLock){
            //6.2 得到锁，开启新线程实现缓存重建
            //这里用一个线程池
            CACHE_REBUILD_EXECUTOR.submit(() ->{
                //缓存重建（即重新查询数据库，再把它写到缓存中）
                try {
                    //查询数据库，写入缓存
                    R r1 = dbFallback.apply(id);
                    this.setWithLogicalExpire(key,r1,time,timeUnit);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    //一定要释放锁
                    unlock(lockKey);
                }
            });
        }
        //6.3 返回过期的商铺信息
        return r;
    }
    private Boolean trylock(String lock_key){
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(lock_key, "1", 10, TimeUnit.SECONDS);
        return BooleanUtil.isTrue(flag);
    }

    private void unlock(String lock_key){
        stringRedisTemplate.delete(lock_key);
    }
}

