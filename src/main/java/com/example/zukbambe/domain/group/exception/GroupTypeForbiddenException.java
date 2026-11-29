package com.example.zukbambe.domain.group.exception;

import com.example.zukbambe.global.error.exception.ZukBamException;

public class GroupTypeForbiddenException extends ZukBamException {
    public GroupTypeForbiddenException() {
        super(GroupErrorCode.GROUP_TYPE_FORBIDDEN);
    }
}
