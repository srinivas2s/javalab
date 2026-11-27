package com.javalab.service.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class CurriculumSeedService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CurriculumSeedService.class);

    private final Module1FoundationsSeed module1;
    private final Module2OopSeed module2;
    private final Module3CoreApisSeed module3;
    private final Module4ModernJavaSeed module4;

    public CurriculumSeedService(
            Module1FoundationsSeed module1,
            Module2OopSeed module2,
            Module3CoreApisSeed module3,
            Module4ModernJavaSeed module4) {
        this.module1 = module1;
        this.module2 = module2;
        this.module3 = module3;
        this.module4 = module4;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var lastFoundations = module1.seed();
        var lastOop = module2.seed(lastFoundations);
        var exceptionsTopic = module3.seed(lastOop);
        module4.seed(exceptionsTopic.collectionsTopic(), exceptionsTopic.exceptionsTopic());
        log.info("JavaLab curriculum seed verified across all 4 modules.");
    }
}
