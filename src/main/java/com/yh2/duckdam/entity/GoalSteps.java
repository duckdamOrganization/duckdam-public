// =============================================
// 3) GoalSteps 엔티티 수정 (scheduledTime 추가)
// 파일: com.yh2.duckdam.entity.GoalSteps
// =============================================
package com.yh2.duckdam.entity;

public class GoalSteps {
    private Long goalId;
    private int stepOrder;
    private String stepTitle;
    private String stepContent;
    private String frequency;
    private String whenText;
    private String scheduledTime; // ✅ 추가 ("HH:mm")
    private String difficulty;
    private String metric;
    private int rewardPoint;
    private int gracePeriodMinutes;

    public Long getGoalId() { return goalId; }
    public void setGoalId(Long goalId) { this.goalId = goalId; }

    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }

    public String getStepTitle() { return stepTitle; }
    public void setStepTitle(String stepTitle) { this.stepTitle = stepTitle; }

    public String getStepContent() { return stepContent; }
    public void setStepContent(String stepContent) { this.stepContent = stepContent; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getWhenText() { return whenText; }
    public void setWhenText(String whenText) { this.whenText = whenText; }

    public String getScheduledTime() { return scheduledTime; }
    public void setScheduledTime(String scheduledTime) { this.scheduledTime = scheduledTime; }

    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }

    public int getRewardPoint() { return rewardPoint; }
    public void setRewardPoint(int rewardPoint) { this.rewardPoint = rewardPoint; }

    public int getGracePeriodMinutes() { return gracePeriodMinutes; }
    public void setGracePeriodMinutes(int gracePeriodMinutes) { this.gracePeriodMinutes = gracePeriodMinutes; }
}
