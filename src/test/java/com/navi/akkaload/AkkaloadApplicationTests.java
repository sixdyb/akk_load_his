package com.navi.akkaload;

import com.alibaba.fastjson.JSON;
import com.google.common.collect.Lists;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

//@RunWith(SpringRunner.class)
//@SpringBootTest
//@Rollback(value = false)
public class AkkaloadApplicationTests {

    @Test
    public void contextLoads() {
        int i = 1;
        i = ++i;
        System.out.println(i);
        System.out.println(i);
        System.out.println(i);
        System.out.println(i);
        System.out.println(i);
        System.out.println(i);
    }



}
