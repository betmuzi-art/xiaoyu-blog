package com.xiao.yu.system.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdminGroupUpdateDto {
    @Size(max = 30, message = "Group name must be at most 30 characters")
    private String name;

    @Size(max = 200, message = "Group description must be at most 200 characters")
    private String description;

    @Min(value = 1, message = "群组人数上限必须大于0")
    private Integer maxMembers;
}
