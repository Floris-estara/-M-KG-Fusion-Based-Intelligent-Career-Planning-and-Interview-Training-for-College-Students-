package com.course.c202312010708.coursedesign.mapper;

import com.course.c202312010708.coursedesign.model.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

//注意重要@Mapper
@Mapper
public interface CareerSkillMapper {

        public int addCareer(Career career);
        public int addSkill(Skill skill);
        //职业技能条目都不存在
        public int addCareerSkill(CareerSkill careerSkill);
        public List<Career1> getAllCareer();
        public List<Skill> getAllSkill();
        public List<Career> getAllCareerSkill();
        //职业技能根据职业技能id删除
        public int deleteCareerSkill(int id);
        //职业，先删除关联表再删职业表
        public int deleteCareer(int id);
        //技能，先删除关联表再删技能表
        public int deleteSkill(int id);
        public int deleteCareerSkillByCareer(int id);
        public int deleteCareerSkillBySkill(int id);

        public int updateCareer(Career1 career);
        public int updateSkill(Skill skill);
        public int updateCareerSkill(CareerSkill careerSkill);
        public List<Career1> searchCareerName(String career_name);
        public List<Career> searchCareerByName(String career_name);
        public List<Career> searchCareerBySkill(String skill_name);
        public List<Skill> searchSkillBySkill(String skill_name);

        //职业技能管理页面专用搜索方法
        public List<Career> searchCareerSkillByCareerName(String career_name);
        //学习资源与技能
        //查
        public List<Resource> getAllResouceSkill();
        public CareerSkill getCareerSkillById(int id);
        public List<Resource> getAllLearn();

        public List<Learn1> getAllLearnbyname(String name);
        //增
        //添加学习资源
        public int addSource(Resource resource);
        public int addSource1(Learn1 learn1);
        public int countResourceByUrl(@Param("resource_url") String resource_url);
        //添加关联表
        public int addResourceSkill(ResourceSkill resourceSkill);

        //删
        public int deleteSource(int id);
        //删除关联根据资源
        public int deleteBySource(int id);

        public int deleteSourceSkill(
                @Param("skill_id") Integer skill_id,
                @Param("resource_id") Integer resource_id
        );

        //改
        public int updateSource(Resource resource);
        public int updateSourceSkill(ResourceSkill resourceSkill);
        //分页
        //查找按技能
        public List<Resource> searchResourceBySkill(String skill_name);

        public List<Resource> searchResource();

        /**
         * 多跳查询：根据职业ID获取关联技能列表（含importance权重）
         * 实现知识图谱多跳推理：职业 → career_skills → skills
         */
        public List<Skill> getSkillsByCareerIdWithImportance(@Param("career_id") int career_id);

        /**
         * 根据技能ID获取技能详情
         */
        public Skill getSkillById(@Param("skill_id") Integer skill_id);

        /**
         * 获取所有技能
         */
        public List<Skill> getAllSkills();

}
