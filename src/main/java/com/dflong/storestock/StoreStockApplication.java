package com.dflong.storestock;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.dflong.storestock.mapper")
@EnableDubbo(scanBasePackages = "com.dflong.storestock.rpc")
public class StoreStockApplication {

	public static void main(String[] args) {
		SpringApplication.run(StoreStockApplication.class, args);
	}

}
