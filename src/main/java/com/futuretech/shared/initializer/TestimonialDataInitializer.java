package com.futuretech.shared.initializer;

import com.futuretech.counselor.domain.Testimonial;
import com.futuretech.counselor.infrastructure.persistence.TestimonialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class TestimonialDataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TestimonialDataInitializer.class);

    private final TestimonialRepository testimonialRepository;

    public TestimonialDataInitializer(TestimonialRepository testimonialRepository) {
        this.testimonialRepository = testimonialRepository;
    }

    @Override
    public void run(String... args) {
        if (testimonialRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial testimonials...");

        testimonialRepository.save(Testimonial.builder()
                .studentName("Ahmed Khan")
                .role("BSCS, Final Year")
                .quote("Honestly I was so confused after FSC about which university to pick. My cousin was already here so I came for a visit and the labs just hit different. Now in my final year and I can code better than most people I know who went to other places. Worth it.")
                .starRating(5)
                .initials("AK")
                .sortOrder(1)
                .active(true)
                .build());

        testimonialRepository.save(Testimonial.builder()
                .studentName("Fatima Riaz")
                .role("BBA, Class of 2024")
                .quote("My father was skeptical at first because Future Tech is relatively new but alhamdulillah the teachers really care. Like Ma'am Hira stayed back after class so many times to help us with accounts. That kind of thing you dont get everywhere. Placement team also helped me get an internship at a good firm.")
                .starRating(5)
                .initials("FR")
                .sortOrder(2)
                .active(true)
                .build());

        testimonialRepository.save(Testimonial.builder()
                .studentName("Zara Hussain")
                .role("BSE, Class of 2025")
                .quote("Tbh I only joined because it was close to home but now I tell everyone the teaching quality is actually really solid. The web dev projects we did in 3rd semester were directly useful in my job mashallah. Only wish the canteen had better parathas lol.")
                .starRating(5)
                .initials("ZH")
                .sortOrder(3)
                .active(true)
                .build());

        log.info("Testimonials seeded successfully.");
    }
}
