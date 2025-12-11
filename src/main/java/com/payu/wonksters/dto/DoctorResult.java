package com.payu.wonksters.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoctorResult {
    private String serviceId;
    private List<HealthResult.HealthIssue> issuesFound;
    private List<String> issuesFixed;
    private List<String> issuesPending;
    private List<String> recommendations;
}

