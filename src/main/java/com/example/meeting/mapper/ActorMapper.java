package com.example.meeting.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 本期只检查初始化账号，不查询密码，不实现登录或账号管理。 */
public interface ActorMapper {
    @Select("SELECT COUNT(*) FROM employee WHERE id = #{id} AND status = 1")
    int activeEmployee(@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM manager WHERE id = #{id} AND status = 1")
    int activeManager(@Param("id") Long id);

    @Select("SELECT id FROM employee WHERE id = #{id} AND status = 1 FOR UPDATE")
    Long lockEmployee(@Param("id") Long id);
}
