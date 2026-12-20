package org.example.hw2.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.example.hw2.entity.Stage;

public interface StageMapper extends BaseMapper<Stage> {

    @Select("SELECT * FROM stages WHERE id = #{id} FOR UPDATE")
    Stage selectByIdForUpdate(@Param("id") String id);

    @Update("""
            UPDATE stages
            SET name = #{name},
                description = #{description},
                student_leader_id = #{studentLeaderId}
            WHERE id = #{id}
            """)
    int updateStage(Stage stage);

    @Update("UPDATE stages SET status = 'closed' WHERE id = #{id}")
    int closeStage(@Param("id") String id);
}
