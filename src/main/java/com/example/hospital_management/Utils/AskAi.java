package com.example.hospital_management.Utils;

import java.util.List;

import org.springframework.stereotype.Component;

import com.example.hospital_management.Models.DoctorModel;
import com.example.hospital_management.Repo.DoctorRepo;
import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;

import jakarta.annotation.PostConstruct;

@Component
public class AskAi {

    private final DoctorRepo doctorRepo;
    private String doctorDetails = "";

    public AskAi(DoctorRepo doctorRepo) {
        this.doctorRepo = doctorRepo;
    }

    // ✅ Initialize doctor info once
    @PostConstruct
    private void init() {
        List<DoctorModel> doctors = doctorRepo.findAll();

        StringBuilder sb = new StringBuilder();
        for (DoctorModel doctor : doctors) {
            sb.append("ID:").append(doctor.getId()).append("\n");
            sb.append("Fullname:").append(doctor.getFullname()).append("\n");
            sb.append("Specialization:").append(doctor.getSpecialization()).append("\n");
            sb.append("Experience:").append(doctor.getExperience()).append("\n");
            sb.append("Description:").append(doctor.getDescription()).append("\n\n");
        }
        doctorDetails = sb.toString();
    }

    // ✅ Now returns String (not int)
    public String getRecommendation(String symptoms) {
        if (symptoms == null || symptoms.isEmpty()) return "";

        try {
            Client client = Client.builder()
                    .apiKey("AIzaSyBd_X3SqK9e-TyDVDhPzI1ObJ5IIOqrjKM") // ⚠️ Make sure to hide this key later!
                    .build();

            // 🧠 Smart multi-doctor prompt
            String prompt =
                    "You are an intelligent healthcare recommender system. Analyze the given symptoms carefully and recommend the top 3 most relevant doctors.\n" +
                    "Doctors (with details): " + doctorDetails + "\n" +
                    "Patient Symptoms: " + symptoms + "\n" +
                    "Match the symptoms to the doctor's specialization, description, and experience.\n" +
                    "Prefer doctors whose specialization matches key illness terms (e.g., 'heart' → Cardiologist, 'kidney' → Nephrologist, 'lungs' → Pulmonologist, etc.).\n" +
                    "Return ONLY the top 3 Doctor IDs separated by commas, in order of best fit.\n" +
                    "No extra text, words, or symbols.\n" +
                    "Example Output: 1,5,7";

            GenerateContentResponse response = client.models.generateContent("gemini-2.5-flash", prompt, null);

            String output = response.text();

            if (output != null && !output.isBlank()) {
                // 🧹 Clean unwanted text and spaces
                output = output.replaceAll("[^0-9,]", "").trim();
                System.out.println("AI Doctor IDs: " + output);
                return output;
            } else {
                System.err.println("⚠️ Empty response from AI");
                return "";
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "";
        }
    }
}
