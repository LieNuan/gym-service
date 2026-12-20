package com.blog.gymserver.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public class MemberNoUtil {
    private MemberNoUtil() {}

    public static String generate() {
        String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "M"+time+ ThreadLocalRandom.current().nextInt(100,10000);

    }
}
