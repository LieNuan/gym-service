package com.blog.gymserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
//开启定时任务，爽约标记等后台任务依赖此开关
@EnableScheduling
public class GymServerApplication {
    public static void main(String[] args) {
        ConfigurableApplicationContext context = SpringApplication.run(GymServerApplication.class, args);
        System.out.println(context.getBeanFactory());
        System.out.println(context.getEnvironment());
    }

}
