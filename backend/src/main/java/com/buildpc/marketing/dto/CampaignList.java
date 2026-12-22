package com.buildpc.marketing.dto;

import com.buildpc.common.web.PageResponse;
import jakarta.validation.constraints.NotNull;

public record CampaignList(@NotNull Long subscribers, @NotNull PageResponse<EmailCampaign> page) {
}
