package com.blog.pojo.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量生成排期结果
 */
@Data
public class ScheduleBatchResultVO implements Serializable {

    /** 成功生成条数 */
    private Integer createdCount;

    /** 跳过条数 */
    private Integer skippedCount;

    /** 跳过原因，便于前端提示哪几场没生成 */
    private List<String> skipReasons;
}
