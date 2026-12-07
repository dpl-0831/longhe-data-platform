package com.agrismart.platform.file.vo;

/**
 * 业务附件信息。
 *
 * @param id          文件 id
 * @param name        原始文件名
 * @param url         访问地址
 * @param size        字节数
 * @param contentType MIME 类型
 * @param bizType     业务类型：task/repair/lab/trace/alert
 * @param createdAt   上传时间
 */
public record FileVO(
    Long id,
    String name,
    String url,
    long size,
    String contentType,
    String bizType,
    String createdAt
) {
}
