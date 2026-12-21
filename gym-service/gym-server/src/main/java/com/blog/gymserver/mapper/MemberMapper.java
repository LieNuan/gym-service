package com.blog.gymserver.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.blog.pojo.entity.Member;
import com.blog.pojo.vo.MemberTypeStatVO;
import com.blog.pojo.vo.MemberVO;
import com.blog.result.Result;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MemberMapper extends BaseMapper<Member> {

    /**
     * 按会员类型统计人数，t_member 有逻辑删除列，手写 SQL 必须显式过滤 deleted = 0
     */
    @Select("SELECT member_type AS memberType, COUNT(*) AS `count` FROM t_member "
            + "WHERE deleted = 0 GROUP BY member_type")
    List<MemberTypeStatVO> countByMemberType();
}
