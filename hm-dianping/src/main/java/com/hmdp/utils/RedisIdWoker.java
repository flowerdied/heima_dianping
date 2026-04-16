package com.hmdp.utils;

import com.sun.corba.se.spi.servicecontext.ServiceContextData;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class RedisIdWoker {
    public RedisIdWoker(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    private final StringRedisTemplate stringRedisTemplate;

    /*
    开始时间戳
    */
     private static  final long BEGIN_TIMESTAMP = 1767225600;
     /*
     序列号位数
      */
     private static final long COUNT_BITS = 32;
    public long nextId(String keyPrefix){
        //1. 生成时间戳:用现在的时间秒数减去初始的时间秒数即可得时间戳
        LocalDateTime now = LocalDateTime.now();
        long nowSecond = now.toEpochSecond(ZoneOffset.UTC);
        long timestamp =  nowSecond - BEGIN_TIMESTAMP;
        //2. 生成序列号
        //2.1 这里的序列号可以设定成一天一个序列号，可以有效防止数据被撑爆，所以我们可以先获取当天时间再添加到后面
        String date = now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd"));
        Long count = stringRedisTemplate.opsForValue().increment("icr:" + keyPrefix + ":" + date);
        //3. 拼接并返回
        return timestamp << COUNT_BITS | count;
    }

    /*public static void main(String[] args) {
        LocalDateTime localDateTime = LocalDateTime.of(2026, 1, 1, 0, 0, 0);
        long second = localDateTime.toEpochSecond(ZoneOffset.UTC);
        System.out.println(second);
    }*/
}
