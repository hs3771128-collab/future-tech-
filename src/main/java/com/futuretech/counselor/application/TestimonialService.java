package com.futuretech.counselor.application;

import com.futuretech.counselor.domain.Testimonial;
import com.futuretech.counselor.infrastructure.persistence.TestimonialRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class TestimonialService {

    private final TestimonialRepository repository;

    public TestimonialService(TestimonialRepository repository) {
        this.repository = repository;
    }

    public List<Testimonial> getActiveTestimonials() {
        List<Testimonial> all = repository.findByActiveTrueOrderBySortOrder();
        List<Testimonial> featured = all.stream().filter(Testimonial::isFeatured).toList();
        List<Testimonial> rest = all.stream().filter(t -> !t.isFeatured()).toList();
        List<Testimonial> result = new java.util.ArrayList<>(featured);
        result.addAll(rest);
        return result;
    }

    public List<Testimonial> getFeaturedTestimonials() {
        return repository.findByFeaturedTrueAndActiveTrueOrderBySortOrder();
    }

    public List<Testimonial> getAllTestimonials() {
        return repository.findAllByOrderBySortOrder();
    }

    public List<Testimonial> getPendingTestimonials() {
        return repository.findByActiveFalseOrderBySubmittedAtDesc();
    }

    public Testimonial createTestimonial(String studentName, String role, String quote,
                                          int starRating, String initials, int sortOrder) {
        Testimonial testimonial = new Testimonial();
        testimonial.setStudentName(studentName);
        testimonial.setRole(role);
        testimonial.setQuote(quote);
        testimonial.setStarRating(starRating);
        testimonial.setInitials(initials);
        testimonial.setSortOrder(sortOrder);
        testimonial.setActive(true);
        return repository.save(testimonial);
    }

    public Testimonial submitTestimonial(UUID studentId, String studentName, String role,
                                          String quote, int starRating) {
        Testimonial testimonial = new Testimonial();
        testimonial.setStudentId(studentId);
        testimonial.setStudentName(studentName);
        testimonial.setRole(role);
        testimonial.setQuote(quote);
        testimonial.setStarRating(starRating);
        testimonial.setInitials(studentName.chars().filter(Character::isUpperCase)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString());
        testimonial.setActive(false);
        testimonial.setFeatured(false);
        testimonial.setSortOrder(0);
        return repository.save(testimonial);
    }

    public Testimonial updateTestimonial(UUID id, String studentName, String role, String quote,
                                          int starRating, String initials, int sortOrder, boolean active) {
        Testimonial testimonial = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Testimonial not found: " + id));
        testimonial.setStudentName(studentName);
        testimonial.setRole(role);
        testimonial.setQuote(quote);
        testimonial.setStarRating(starRating);
        testimonial.setInitials(initials);
        testimonial.setSortOrder(sortOrder);
        testimonial.setActive(active);
        return repository.save(testimonial);
    }

    public Testimonial approveTestimonial(UUID id) {
        Testimonial testimonial = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Testimonial not found: " + id));
        testimonial.setActive(true);
        return repository.save(testimonial);
    }

    public Testimonial toggleFeatured(UUID id, boolean featured) {
        Testimonial testimonial = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Testimonial not found: " + id));
        testimonial.setFeatured(featured);
        return repository.save(testimonial);
    }

    public void deleteTestimonial(UUID id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Testimonial not found: " + id);
        }
        repository.deleteById(id);
    }
}
