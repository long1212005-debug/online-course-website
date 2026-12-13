package com.soa.course_service.repository;

import org.springframework.data.jpa.repository.Query;
import java.util.Optional;
import com.soa.course_service.entity.Course;
import com.soa.course_service.entity.Video;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface VideoRepository extends JpaRepository<Video, Long> {
    @Query("select v.course.id from Video v where v.id = :videoId")
    Optional<Long> courseIdForVideo(Long videoId);

    List<Video> findByCourse(Course course);
}
