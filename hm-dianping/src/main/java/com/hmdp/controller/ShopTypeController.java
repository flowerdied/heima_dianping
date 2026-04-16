package com.hmdp.controller;


import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.service.IShopTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/shop-type")
public class ShopTypeController {
    @Resource
    private IShopTypeService typeService;
    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @GetMapping("list")
    public Result queryTypeList() {
        List<ShopType> typeList = typeService
                .query().orderByAsc("sort").list();
//        String key = "cache:shop-type-list";
//        //  1.查询缓存是否有店铺类型
//        String shopTypeJson = stringRedisTemplate.opsForValue().get(key);
//        //  2.如果有直接返回
//        if (StrUtil.isNotBlank(shopTypeJson)) {
//            List<ShopType> shopType= JSONUtil.toList(shopTypeJson, ShopType.class);
//            return Result.ok(shopType);
//        }
//        //  3.如果没有，则去数据库查询
//        List<ShopType> typeList = typeService
//                .query().orderByAsc("sort").list();
//        //  4.数据库没有报错
//        if(typeList==null){
//            return Result.fail("没有对应的商铺类型");
//        }
//        //  5.数据库有的话写入缓存
//        stringRedisTemplate.opsForValue().set(key,JSONUtil.toJsonStr(typeList));
        //  6.返回
        return Result.ok(typeList);
    }
}
