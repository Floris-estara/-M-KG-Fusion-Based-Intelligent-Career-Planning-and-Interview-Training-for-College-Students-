package com.course.c202312010708.coursedesign.service;

import com.course.c202312010708.coursedesign.model.*;
import com.github.pagehelper.PageInfo;
import org.apache.ibatis.annotations.Param;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

public interface CareerService {
    //职业差距
    boolean addMatchAndGap(CareerMatchResult matchResult, CareerGapAnalysis gapAnalysis);
    PageInfo<CareerMatchResult> getMatchWithGapByPage(int pageNum, int pageSize, String top1Job, BigDecimal minScore);
    CareerMatchResult getMatchWithGapByMatchId(Integer matchId);
    boolean updateMatchAndGap(CareerMatchResult matchResult, CareerGapAnalysis gapAnalysis);
    boolean deleteMatchAndGap(Integer matchId);
    List<CareerMatchResult> searchMatchByCondition(String top1Job, BigDecimal minScore);
    boolean updateGapFileUrl(Integer matchId, String fileUrl);
    String uploadFile(MultipartFile file);

    //职业和技能详情
    //查找
    public List<Career> getAllCareerSkill();
    public List<Skill> searchSkillBySkill(String skill_name);
    //删除
    public int deleteCareerSkill(int id);
    public int deleteCareer(int id);
    public int deleteSkill(int id);
    public CareerSkill getCareerSkillById(int id);
    //增加
    public int addCareer(Career career);
    public int addSkill(Skill skill);
    public int addCareerSkill(Career career);
    //只添加一个表
    public int addCareerSkill1(CareerSkill careerSkill);
    //修改
    public int updateCareer(Career1 career);
    public int updateSkill(Skill skill);
    public int updateCareerSkill(CareerSkill careerSkill);

    //分页
    public PageInfo<Career1> getAllCareer1ByPage(int pageNum, int pageSize);
    public PageInfo<Career> getAllCareerByPage(int pageNum, int pageSize);
    public PageInfo<Skill> getAllSkillByPage(int pageNum, int pageSize);

    //查询
    public List<Career> searchCareerByName(String career_name);
    public List<Career> searchCareerBySkill(String skill_name);
    public List<Career1> searchCareerName(String career_name);

    //职业技能管理页面专用搜索方法
    public List<Career> searchCareerSkillByCareerName(String career_name);
    public List<Career> searchCareerSkillBySkillName(String skill_name);

    //资源增删改查
    public List<Resource> getAllResouceSkill();
    public int addSource1(Learn1 learn1);
    //增
    //添加学习资源
    public int addSource(Resource resource);
    /** 仅插入资源表（不创建技能与关联） */
    public int addResourceOnly(Resource resource);
    /** 用于导入去重：按 URL 计数 */
    public int countResourceByUrl(@Param("resource_url") String resource_url);
    //添加关联表
    public int addResourceSkill(ResourceSkill resourceSkill);

    //删
    public int deleteSource(int id);
    public int deleteBySource(int id);

    public int deleteSourceSkill(
            @Param("skill_id") Integer skill_id,
            @Param("resource_id") Integer resource_id
    );
    public List<Learn1> getAllLearnbyname(String name);

    //改
    public int updateSource(Resource resource);
    public int updateSourceSkill(ResourceSkill resourceSkill);

    //分页
    public PageInfo<Resource> getAllResourceByPage(int pageNum, int pageSize);
    //查找按技能
    public List<Resource> searchResourceBySkill(String skill_name);
    public List<Resource> getAllLearn();
    public PageInfo<Resource> getAllLearnByPage(int pageNum, int pageSize);

    public PageInfo<Resource> getSourceByPage(int pageNum, int pageSize);


}