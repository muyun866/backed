package com.example.meeting.service;

import com.example.meeting.common.BusinessException;
import com.example.meeting.common.ResultCode;
import com.example.meeting.mapper.ActorMapper;
import org.springframework.stereotype.Service;

/** 编号检查只适用于本地练习，不等于身份认证。 */
@Service
public class ActorService {
    private final ActorMapper mapper;

    public ActorService(ActorMapper mapper) { this.mapper = mapper; }

    public void checkEmployee(Long id) {
        if (id == null || id <= 0 || mapper.activeEmployee(id) != 1) {
            throw new BusinessException(ResultCode.INVALID_ACTOR);
        }
    }

    public void checkManager(Long id) {
        if (id == null || id <= 0 || mapper.activeManager(id) != 1) {
            throw new BusinessException(ResultCode.INVALID_ACTOR);
        }
    }

    public void lockEmployee(Long id) {
        if (id == null || id <= 0 || mapper.lockEmployee(id) == null) {
            throw new BusinessException(ResultCode.INVALID_ACTOR);
        }
    }
}
