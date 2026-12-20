package org.example.hw2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.example.hw2.entity.Project;

public interface ProjectMapper extends BaseMapper<Project> {

    @Select("SELECT * FROM projects WHERE id = #{id} FOR UPDATE")
    Project selectByIdForUpdate(@Param("id") String id);

    @Update("UPDATE projects SET status = 'closed' WHERE id = #{id}")
    int closeProject(@Param("id") String id);
}
