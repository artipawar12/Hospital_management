package com.example.hospital_management.Controllers;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.hospital_management.Models.DoctorModel;
import com.example.hospital_management.Repo.AppointmentRepo;
import com.example.hospital_management.Repo.DoctorRepo;
import com.example.hospital_management.Utils.AskAi;

@RestController
@CrossOrigin("*")
@RequestMapping("/api")
public class RecommandationController {

    @Autowired
    private AskAi askAi;

    @Autowired
    private DoctorRepo doctorRepo;

    @Autowired
    private AppointmentRepo appointmentRepo;

    // ✅ AI Recommendation based on symptoms (multi-doctor support)
    @GetMapping("/ai")
    public List<DoctorModel> getRecommendation(@RequestParam(required = false) String symptoms) {
        String querySymptoms = symptoms;

        // 🔹 fallback: if frontend didn’t send symptoms, use last appointment’s
        if (querySymptoms == null || querySymptoms.isEmpty()) {
            if (appointmentRepo.count() == 0) {
                return new ArrayList<>();
            }
            querySymptoms = appointmentRepo.findAll()
                    .get((int) (appointmentRepo.count() - 1))
                    .getSymptoms();
        }

        // 🔹 Ask AI (expects string like "1,3,5")
        String doctorIdsString = askAi.getRecommendation(querySymptoms);
        List<DoctorModel> recommendedDoctors = new ArrayList<>();

        try {
            // 🧹 Clean and split comma-separated IDs
            if (doctorIdsString != null && !doctorIdsString.isBlank()) {
                String cleaned = doctorIdsString.replaceAll("[^0-9,]", "");
                String[] ids = cleaned.split(",");

                for (String idStr : ids) {
                    if (!idStr.isBlank()) {
                        try {
                            Long id = Long.parseLong(idStr.trim());
                            doctorRepo.findById(id).ifPresent(recommendedDoctors::add);
                        } catch (NumberFormatException nfe) {
                            System.err.println("⚠️ Invalid ID format from AI: " + idStr);
                        }
                    }
                }
            } else {
                System.err.println("⚠️ No valid doctor IDs received from AI.");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        System.out.println("✅ Recommended Doctors: " + recommendedDoctors.size());
        return recommendedDoctors;
    }
}
