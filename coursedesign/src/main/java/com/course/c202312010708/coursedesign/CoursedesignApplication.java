package com.course.c202312010708.coursedesign;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.course.c202312010708.coursedesign.mapper")
public class CoursedesignApplication {

    public static void main(String[] args) {
        SpringApplication.run(CoursedesignApplication.class, args);
    }
}
