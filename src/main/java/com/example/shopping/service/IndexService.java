package com.example.shopping.service;

import com.example.shopping.entity.Product;
import com.example.shopping.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 启动时自动 seed 一批模拟商品数据（笔记本 / 手机 / 耳机）
 */
@Service
public class IndexService implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(IndexService.class);

    private final ProductRepository productRepo;

    @Value("${eval.auto-seed:true}")
    private boolean autoSeed;

    public IndexService(ProductRepository productRepo) {
        this.productRepo = productRepo;
    }

    @Override
    public void run(String... args) {
        if (!autoSeed) return;
        if (productRepo.count() > 0) {
            log.info("已有 {} 条商品数据，跳过 seed", productRepo.count());
            return;
        }
        seed();
    }

    public void seed() {
        List<Product> products = List.of(
                // ============ 笔记本 ============
                Product.builder().name("联想小新 Pro 14 AI 版").category("笔记本")
                        .cpuModel("Intel Core Ultra 5 125H").gpuModel("Intel Arc Graphics")
                        .ramGb(16).storageGb(1024).price(4999.0).sales7d(1200).rating(4.7)
                        .description("轻薄本 32G内存 酷睿Ultra AI 全能办公")
                        .imageUrl("https://example.com/lenovo-pro14.jpg").build(),
                Product.builder().name("华硕 ROG 魔霸 7 Plus").category("笔记本")
                        .cpuModel("AMD Ryzen 9 7945HX").gpuModel("NVIDIA RTX 4090")
                        .ramGb(32).storageGb(2048).price(19999.0).sales7d(350).rating(4.8)
                        .description("游戏本 满血RTX4090 17英寸 240Hz 游戏电竞")
                        .imageUrl("https://example.com/rog-strix.jpg").build(),
                Product.builder().name("MacBook Pro 16 M4 Pro").category("笔记本")
                        .cpuModel("Apple M4 Pro").gpuModel("Apple M4 Pro GPU")
                        .ramGb(36).storageGb(2048).price(27999.0).sales7d(500).rating(4.9)
                        .description("苹果笔记本 Liquid Retina XDR 显示屏 专业创作")
                        .imageUrl("https://example.com/mbp-m4.jpg").build(),
                Product.builder().name("戴尔灵越 16 Plus 7640").category("笔记本")
                        .cpuModel("Intel Core i7-13700H").gpuModel("NVIDIA RTX 4060")
                        .ramGb(16).storageGb(1024).price(8999.0).sales7d(800).rating(4.5)
                        .description("戴尔笔记本 游戏本 商务办公 RTX4060")
                        .imageUrl("https://example.com/dell-inspiron.jpg").build(),
                Product.builder().name("华为 MateBook X Pro 2024").category("笔记本")
                        .cpuModel("Intel Core Ultra 7 155H").gpuModel("Intel Arc Graphics")
                        .ramGb(16).storageGb(1024).price(11999.0).sales7d(600).rating(4.6)
                        .description("华为MateBook 轻薄本 3.1K OLED 触摸屏 商务")
                        .imageUrl("https://example.com/matebook-x.jpg").build(),
                Product.builder().name("RedmiBook Pro 15 2024").category("笔记本")
                        .cpuModel("Intel Core i5-14500H").gpuModel("Intel Arc Graphics")
                        .ramGb(16).storageGb(512).price(4299.0).sales7d(2000).rating(4.3)
                        .description("小米红米笔记本 性价比 学生 办公")
                        .imageUrl("https://example.com/redmibook.jpg").build(),
                Product.builder().name("机械革命 极光 Pro").category("笔记本")
                        .cpuModel("Intel Core i7-14650HX").gpuModel("NVIDIA RTX 4070")
                        .ramGb(16).storageGb(1024).price(9999.0).sales7d(450).rating(4.4)
                        .description("游戏本 RTX4070 16英寸 2K 165Hz")
                        .imageUrl("https://example.com/jiguang.jpg").build(),

                // ============ 手机 ============
                Product.builder().name("iPhone 16 Pro Max 256G").category("手机")
                        .cpuModel("Apple A18 Pro").gpuModel("Apple GPU")
                        .ramGb(8).storageGb(256).price(9999.0).sales7d(5000).rating(4.9)
                        .description("苹果手机 钛金属 A18 Pro 摄像升级 USB-C")
                        .imageUrl("https://example.com/iphone16pm.jpg").build(),
                Product.builder().name("华为 Mate 60 Pro 12+512").category("手机")
                        .cpuModel("麒麟 9000S").gpuModel("麒麟 GPU")
                        .ramGb(12).storageGb(512).price(6999.0).sales7d(4000).rating(4.8)
                        .description("华为手机 卫星通信 麒麟9000S 曲面屏")
                        .imageUrl("https://example.com/mate60pro.jpg").build(),
                Product.builder().name("小米 15 Pro").category("手机")
                        .cpuModel("骁龙 8 Gen 4").gpuModel("Adreno 850")
                        .ramGb(12).storageGb(256).price(4999.0).sales7d(3500).rating(4.6)
                        .description("小米手机 徕卡光学 骁龙8Gen4 小尺寸旗舰")
                        .imageUrl("https://example.com/mi15pro.jpg").build(),
                Product.builder().name("三星 Galaxy S25 Ultra").category("手机")
                        .cpuModel("骁龙 8 Gen 4").gpuModel("Adreno 850")
                        .ramGb(12).storageGb(256).price(9699.0).sales7d(800).rating(4.5)
                        .description("三星手机 S Pen 2亿像素 钛边框")
                        .imageUrl("https://example.com/s25u.jpg").build(),

                // ============ 耳机 ============
                Product.builder().name("AirPods Pro 3").category("耳机")
                        .cpuModel("Apple H3").gpuModel("-")
                        .ramGb(0).storageGb(0).price(1899.0).sales7d(8000).rating(4.8)
                        .description("苹果耳机 主动降噪 USB-C H3芯片")
                        .imageUrl("https://example.com/app3.jpg").build(),
                Product.builder().name("索尼 WH-1000XM6").category("耳机")
                        .cpuModel("-").gpuModel("-")
                        .ramGb(0).storageGb(0).price(2899.0).sales7d(1500).rating(4.9)
                        .description("索尼头戴耳机 行业TOP降噪 30小时续航")
                        .imageUrl("https://example.com/sony-wh.jpg").build(),
                Product.builder().name("华为 FreeBuds Pro 4").category("耳机")
                        .cpuModel("-").gpuModel("-")
                        .ramGb(0).storageGb(0).price(1488.0).sales7d(5000).rating(4.5)
                        .description("华为耳机 星闪 超感知原声 蓝牙")
                        .imageUrl("https://example.com/fbpro4.jpg").build(),

                // ============ 平板 ============
                Product.builder().name("iPad Pro 12.9 M4 256G").category("平板")
                        .cpuModel("Apple M4").gpuModel("Apple M4 GPU")
                        .ramGb(16).storageGb(256).price(8999.0).sales7d(1200).rating(4.8)
                        .description("苹果平板 M4 芯片 全屏 Liquid Retina XDR")
                        .imageUrl("https://example.com/ipadpro.jpg").build(),
                Product.builder().name("华为 MatePad Pro 13.2").category("平板")
                        .cpuModel("麒麟 9000S").gpuModel("麒麟 GPU")
                        .ramGb(12).storageGb(512).price(5199.0).sales7d(900).rating(4.6)
                        .description("华为平板 柔光纸 13.2英寸 OLED")
                        .imageUrl("https://example.com/matepad.jpg").build()
        );

        productRepo.saveAll(products);
        log.info("✅ Seed {} 条商品数据", products.size());
    }
}
