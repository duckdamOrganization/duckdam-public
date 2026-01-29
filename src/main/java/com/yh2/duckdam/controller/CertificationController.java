    package com.yh2.duckdam.controller;

    import com.yh2.duckdam.service.CertificationService;
    import org.springframework.http.HttpStatus;
    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.*;
    import org.springframework.web.multipart.MultipartFile;

    @RestController
    @RequestMapping("/duckdam/v1/certifications")
    public class CertificationController {
         // 생성자 주입 대신 필드 주입 (간단함)
        private CertificationService certifications;

        // 생성자 주입 방식 (권장)
        public CertificationController(CertificationService certifications) {
            this.certifications = certifications;
        }


        @PostMapping(consumes = {"multipart/form-data"})
        public ResponseEntity<Object> createCertification(
                @RequestParam(value = "image", required = false) MultipartFile image,
                @RequestHeader("Authorization") String token,
                @RequestParam(value = "tag", required = true) String tag,
                @RequestParam(value = "content", required = true) String review,
                @RequestParam(value = "goalId", required = true) Long goalId,
                @RequestParam(value = "stepId", required = true) Long stepId

        ) {

            try
            {
                certifications.certifySchedule(token, tag, review, image, goalId, stepId);
                return ResponseEntity.status(201).build();
            } catch (Exception e)
            {
                return ResponseEntity.status(400).build();
            }
        }
    }