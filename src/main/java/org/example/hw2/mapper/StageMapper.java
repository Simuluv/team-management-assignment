package org.example.hw2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.hw2.entity.Stage;

public interface StageMapper extends BaseMapper<Stage> {

    @Select("SELECT * FROM stages WHERE id = #{id} FOR UPDATE")
    Stage selectByIdForUpdate(@Param("id") String id);
}
