package com.course.c202312010708.coursedesign.service.impl;

import com.course.c202312010708.coursedesign.mapper.CareerGapAnalysisMapper;
import com.course.c202312010708.coursedesign.mapper.CareerMatchResultMapper;
import com.course.c202312010708.coursedesign.mapper.CareerSkillMapper;
import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.CareerService;
import com.course.c202312010708.coursedesign.utils.Result;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class CareerServiceImpl implements CareerService {

    @Autowired
    private CareerMatchResultMapper matchResultMapper;
    @Autowired
    private CareerGapAnalysisMapper gapAnalysisMapper;
    @Autowired
    private CareerSkillMapper careerSkillMapper;


    /**
     * 关联新增：先增匹配结果（获取自增ID），再增差距分析
     */
    @Transactional // 事务管理：要么都成功，要么都回滚
    @Override
    public boolean addMatchAndGap(CareerMatchResult matchResult, CareerGapAnalysis gapAnalysis) {
        matchResult.setMatchTime(new Date());
        int matchRows = matchResultMapper.addCareerMatchResult(matchResult); // 新增后自动填充matchId

        gapAnalysis.setMatchId(matchResult.getMatchId()); // 关联匹配ID
        gapAnalysis.setAnalysisTime(new Date());
        int gapRows = gapAnalysisMapper.addCareerGapAnalysis(gapAnalysis);

        return matchRows > 0 && gapRows > 0;
    }

    /**
     * 分页查询：PageHelper.startPage必须放在查询前
     */
    @Override
    public PageInfo<CareerMatchResult> getMatchWithGapByPage(int pageNum, int pageSize, String top1Job, BigDecimal minScore) {
        PageHelper.startPage(pageNum, pageSize); // 分页插件：开启分页
        List<CareerMatchResult> matchList = matchResultMapper.selectMatchWithGapByPage(top1Job, minScore); // 关联查询差距分析
        return new PageInfo<>(matchList); // 封装分页结果（list+total+分页参数）
    }

    /**
     * 详情查询：关联查询差距分析
     */
    @Override
    public CareerMatchResult getMatchWithGapByMatchId(Integer matchId) {
        CareerMatchResult matchResult = matchResultMapper.selectCareerMatchResultByMatchId(matchId);
        if (matchResult != null) {
            CareerGapAnalysis gapAnalysis = gapAnalysisMapper.selectCareerGapAnalysisByMatchId(matchId);
            matchResult.setCareerGapAnalysis(gapAnalysis); // 封装差距分析数据
        }
        return matchResult;
    }

    /**
     * 关联更新：分别更新匹配结果和差距分析
     */
    @Transactional
    @Override
    public boolean updateMatchAndGap(CareerMatchResult matchResult, CareerGapAnalysis gapAnalysis) {
        boolean matchSuccess = matchResultMapper.updateCareerMatchResult(matchResult);
        gapAnalysis.setMatchId(matchResult.getMatchId());
        boolean gapSuccess = gapAnalysisMapper.updateCareerGapAnalysis(gapAnalysis);
        return matchSuccess || gapSuccess; // 任一更新成功即返回true
    }

    /**
     * 关联删除：先删差距分析，再删匹配结果（避免外键约束）
     */
    @Transactional
    @Override
    public boolean deleteMatchAndGap(Integer matchId) {
        int gapRows = gapAnalysisMapper.deleteCareerGapAnalysisByMatchId(matchId);
        if (gapRows <= 0) {
            return false;
        }
        int matchRows = matchResultMapper.deleteCareerMatchResultByMatchId(matchId);
        return matchRows > 0;
    }

    /**
     * 条件搜索（无分页）
     */
    @Override
    public List<CareerMatchResult> searchMatchByCondition(String top1Job, BigDecimal minScore) {
        return matchResultMapper.searchCareerMatchResultByCondition(top1Job, minScore);
    }

    /**
     * 单独更新文件地址（用于文件绑定）
     */
    @Override
    public boolean updateGapFileUrl(Integer matchId, String fileUrl) {
        CareerGapAnalysis gapAnalysis = new CareerGapAnalysis();
        gapAnalysis.setMatchId(matchId);
        gapAnalysis.setFileUrl(fileUrl);
        return gapAnalysisMapper.updateCareerGapAnalysis(gapAnalysis);
    }

    /**
     * 文件上传实现：保存到D:/upload，生成UUID文件名避免重复
     */
    @Override
    public String uploadFile(MultipartFile file) {
        File saveFile = new File("D:/upload/");
        if (!saveFile.exists()) {
            saveFile.mkdirs(); // 目录不存在则创建
        }
        // 生成唯一文件名（UUID+原文件名后缀）
        String fileName = UUID.randomUUID().toString() + file.getOriginalFilename();
        try {
            file.transferTo(new File(saveFile, fileName)); // 保存文件
            return fileName;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    @Override
    public List<Career> getAllCareerSkill() {
        return careerSkillMapper.getAllCareerSkill();
    }

    @Override
    public List<Skill> searchSkillBySkill(String skill_name) {
        return careerSkillMapper.searchSkillBySkill(skill_name);
    }

    @Transactional
    @Override
    public int deleteCareerSkill(int id) {
        return careerSkillMapper.deleteCareerSkill(id);
    }

    @Override
    public int deleteCareer(int id) {
        // 保护系统基础数据（ID <= 20 为系统初始化数据）
        if (id <= 20) {
            throw new RuntimeException("系统基础数据，禁止删除");
        }

        int result=careerSkillMapper.deleteCareerSkillByCareer(id);
        if(result>0){
            return careerSkillMapper.deleteCareer(id);
        }
        return careerSkillMapper.deleteCareer(id);
    }

    @Override
    public int deleteSkill(int id) {
        // 保护系统基础数据（ID <= 50 为系统初始化数据）
        if (id <= 50) {
            throw new RuntimeException("系统基础数据，禁止删除");
        }

        int result=careerSkillMapper.deleteCareerSkillBySkill(id);
        if(result>0){
            return careerSkillMapper.deleteSkill(id);
        }
        return careerSkillMapper.deleteSkill(id);
    }

    @Override
    public CareerSkill getCareerSkillById(int id) {
        return careerSkillMapper.getCareerSkillById(id);
    }

    @Override
    public int addCareer(Career career) {
        return careerSkillMapper.addCareer(career);
    }

    @Override
    public int addSkill(Skill skill) {
        return careerSkillMapper.addSkill(skill);
    }

    @Transactional
    @Override
    public int addCareerSkill(Career career) {
       int result1=careerSkillMapper.addCareer(career);
       int result2=careerSkillMapper.addSkill(career.getSkill());
        CareerSkill  careerSkill = career.getCareerSkill();
        careerSkill.setCareer_id(career.getId());
        careerSkill.setSkill_id(career.getSkill().getId());
       if(result1>0 && result2>0){
           return careerSkillMapper.addCareerSkill(careerSkill);
       }
        return 0;
    }

    @Override
    public int addCareerSkill1(CareerSkill careerSkill) {
        return careerSkillMapper.addCareerSkill(careerSkill);
    }

    @Override
    public int updateCareer(Career1 career) {
        return careerSkillMapper.updateCareer(career);
    }

    @Override
    public int updateSkill(Skill skill) {
        return careerSkillMapper.updateSkill(skill);
    }

    @Override
    public int updateCareerSkill(CareerSkill careerSkill) {
        return careerSkillMapper.updateCareerSkill(careerSkill);
    }

    @Override
    public PageInfo<Career1> getAllCareer1ByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Career1> list = careerSkillMapper.getAllCareer();
        return new  PageInfo<>(list);
    }

    @Override
    public PageInfo<Career> getAllCareerByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Career> list = careerSkillMapper.getAllCareerSkill();
        return new  PageInfo<>(list);
    }

    @Override
    public PageInfo<Skill> getAllSkillByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Skill> list = careerSkillMapper.getAllSkill();
        return new  PageInfo<>(list);
    }

    @Override
    public List<Career> searchCareerByName(String career_name) {
        return careerSkillMapper.searchCareerByName(career_name);
    }

    @Override
    public List<Career> searchCareerBySkill(String skill_name) {
        return careerSkillMapper.searchCareerBySkill(skill_name);
    }

    @Override
    public List<Career1> searchCareerName(String career_name) {
        return careerSkillMapper.searchCareerName(career_name);
    }

    @Override
    public List<Career> searchCareerSkillByCareerName(String career_name) {
        return careerSkillMapper.searchCareerSkillByCareerName(career_name);
    }

    @Override
    public List<Career> searchCareerSkillBySkillName(String skill_name) {
        return careerSkillMapper.searchCareerBySkill(skill_name);
    }

    @Override
    public List<Resource> getAllResouceSkill() {
        return careerSkillMapper.getAllResouceSkill();
    }

    @Override
    public int addSource1(Learn1 learn1) {
        return careerSkillMapper.addSource1(learn1);
    }


    //添加学习资源
    @Transactional
    @Override
    public int addSource(Resource resource) {
       int result1=careerSkillMapper.addSource(resource);
       int result2=careerSkillMapper.addSkill(resource.getSkill());
       ResourceSkill resourceSkill=new ResourceSkill();
       resourceSkill.setResource_id(resource.getId());
       resourceSkill.setSkill_id(resource.getSkill().getId());
       if(result1>0 && result2>0){
           return careerSkillMapper.addResourceSkill(resourceSkill);
       }
       return 0;
    }

    @Override
    public int addResourceOnly(Resource resource) {
        return careerSkillMapper.addSource(resource);
    }

    @Override
    public int countResourceByUrl(String resource_url) {
        return careerSkillMapper.countResourceByUrl(resource_url);
    }


    @Override
    public int addResourceSkill(ResourceSkill resourceSkill) {
        return careerSkillMapper.addResourceSkill(resourceSkill);
    }

    @Override
    public int deleteSource(int id) {
        return careerSkillMapper.deleteSource(id);
    }

    @Override
    public int deleteBySource(int id) {
        return careerSkillMapper.deleteBySource(id);
    }

    @Override
    public int deleteSourceSkill(Integer skill_id, Integer resource_id) {
        return careerSkillMapper.deleteSourceSkill(skill_id, resource_id);
    }

    @Override
    public List<Learn1> getAllLearnbyname(String name) {
        return careerSkillMapper.getAllLearnbyname(name);
    }

    @Override
    public int updateSource(Resource resource) {
        return careerSkillMapper.updateSource(resource);
    }

    @Override
    public int updateSourceSkill(ResourceSkill resourceSkill) {
        return careerSkillMapper.updateSourceSkill(resourceSkill);
    }

    @Override
    public PageInfo<Resource> getAllResourceByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Resource> list = careerSkillMapper.getAllResouceSkill();
        return new  PageInfo<>(list);
    }

    @Override
    public List<Resource> searchResourceBySkill(String skill_name) {
        return careerSkillMapper.searchResourceBySkill(skill_name);
    }

    @Override
    public List<Resource> getAllLearn() {
        return careerSkillMapper.getAllLearn();
    }

    @Override
    public PageInfo<Resource> getAllLearnByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Resource> list = careerSkillMapper.getAllLearn();
        return new  PageInfo<>(list);
    }

    @Override
    public PageInfo<Resource> getSourceByPage(int pageNum, int pageSize) {
        PageHelper.startPage(pageNum,pageSize);
        List<Resource> list = careerSkillMapper.searchResource();
        return new  PageInfo<>(list);
    }


}