package com.xiao.yu.system.dto.request;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class AdminBatchDeleteMessagesDto {
    @NotEmpty(message = "请选择要删除的消息")
    private List<Long> ids;
}
