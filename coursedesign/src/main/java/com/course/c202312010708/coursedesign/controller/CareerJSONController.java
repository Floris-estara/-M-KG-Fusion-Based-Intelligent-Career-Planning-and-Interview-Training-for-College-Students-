package com.course.c202312010708.coursedesign.controller;

import com.course.c202312010708.coursedesign.mapper.UserMapper;
import com.course.c202312010708.coursedesign.model.*;
import com.course.c202312010708.coursedesign.service.CareerMatchAHPService;
import com.course.c202312010708.coursedesign.service.CareerService;
import com.course.c202312010708.coursedesign.service.impl.AhpCareerHelper;
import com.course.c202312010708.coursedesign.utils.CsvLite;
import com.course.c202312010708.coursedesign.utils.Result;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.Date;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin // 解决跨域问题（前后端分离必备）
@RestController
public class CareerJSONController {

    @Autowired
    CareerService careerService;

    @Autowired
    CareerMatchAHPService ahpService;

    @Autowired
    UserMapper userMapper;

    /**
     * 分页查询+条件搜索（职业名称、最低分数）
     * @param pageNum 页码（默认1）
     * @param pageSize 每页条数（默认10）
     * @param top1Job 匹配职业（模糊搜索）
     * @param minScore 最低匹配分数
     */
    @RequestMapping("careerlistbypage")
    public Result careerlistbypage(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            String top1Job,
            BigDecimal minScore
    ) {
        PageInfo<CareerMatchResult> pageInfo = careerService.getMatchWithGapByPage(pageNum, pageSize, top1Job, minScore);
        return Result.ok().put("data", pageInfo); // 返回分页数据（list+total）
    }

    /**
     * 新增职业匹配+差距分析（关联新增）
     */
    @RequestMapping("addcareer")
    public Result addcareer(
            Integer userId, // 关联的用户ID（必填）
            String top1Job, // 匹配职业（必填）
            BigDecimal matchScore, // 匹配分数（必填）
            String top2Job, // 次优职业（可选）
            BigDecimal top2Score, // 次优分数（可选）
            String skillGap, // 技能缺口（必填）
            String requiredCourse, // 需补充课程（必填）
            String requiredCertificate, // 需考取证书（可选）
            String softSkillGap // 软技能缺口（可选）
    ) {
        // 构建职业匹配实体（自动填充创建时间）
        CareerMatchResult matchResult = new CareerMatchResult();
        matchResult.setUserId(userId);
        matchResult.setTop1Job(top1Job);
        matchResult.setMatchScore(matchScore);
        matchResult.setTop2Job(top2Job);
        matchResult.setTop2Score(top2Score);
        matchResult.setMatchTime(new Date());

        // 构建差距分析实体（关联匹配ID，自动填充创建时间）
        CareerGapAnalysis gapAnalysis = new CareerGapAnalysis();
        gapAnalysis.setSkillGap(skillGap);
        gapAnalysis.setRequiredCourse(requiredCourse);
        gapAnalysis.setRequiredCertificate(requiredCertificate);
        gapAnalysis.setSoftSkillGap(softSkillGap);
        gapAnalysis.setAnalysisTime(new Date());

        boolean result = careerService.addMatchAndGap(matchResult, gapAnalysis);
        return result ? Result.ok("添加成功") : Result.error("添加失败");
    }

    /**
     * 根据匹配ID删除（关联删除：先删差距分析，再删匹配结果）
     */
    @RequestMapping("deletecareerbyid")
    public Result deletecareerbyid(Integer matchId) {
        boolean result = careerService.deleteMatchAndGap(matchId);
        return result ? Result.ok("删除成功") : Result.error("删除失败");
    }

    /**
     * 更新职业匹配+差距分析（非空字段才更新）
     */
    @RequestMapping("updateCareerAndGap")
    public Result updateCareerAndGap(
            Integer matchId, // 匹配ID（必填，定位数据）
            Integer userId,
            String top1Job,
            BigDecimal matchScore,
            String top2Job,
            BigDecimal top2Score,
            String skillGap,
            String requiredCourse,
            String requiredCertificate,
            String softSkillGap,
            String fileUrl // 学习资料地址（文件绑定用）
    ) {
        CareerMatchResult matchResult = new CareerMatchResult();
        matchResult.setMatchId(matchId);
        if (userId != null) matchResult.setUserId(userId);
        if (top1Job != null) matchResult.setTop1Job(top1Job);
        if (matchScore != null) matchResult.setMatchScore(matchScore);
        if (top2Job != null) matchResult.setTop2Job(top2Job);
        if (top2Score != null) matchResult.setTop2Score(top2Score);

        CareerGapAnalysis gapAnalysis = new CareerGapAnalysis();
        gapAnalysis.setMatchId(matchId);
        if (skillGap != null) gapAnalysis.setSkillGap(skillGap);
        if (requiredCourse != null) gapAnalysis.setRequiredCourse(requiredCourse);
        if (requiredCertificate != null) gapAnalysis.setRequiredCertificate(requiredCertificate);
        if (softSkillGap != null) gapAnalysis.setSoftSkillGap(softSkillGap);
        if (fileUrl != null) gapAnalysis.setFileUrl(fileUrl);

        boolean result = careerService.updateMatchAndGap(matchResult, gapAnalysis);
        return result ? Result.ok("更新成功") : Result.error("更新失败");
    }

    /**
     * 条件搜索（无分页）
     */
    @RequestMapping("careerlistbycondition")
    public Result careerlistbycondition(String top1Job, BigDecimal minScore) {
        List<CareerMatchResult> matchList = careerService.searchMatchByCondition(top1Job, minScore);
        return matchList != null && !matchList.isEmpty() ? Result.ok("搜索成功").put("data", matchList) : Result.error("无匹配数据");
    }

    /**
     * 根据匹配ID查询详情（关联查询差距分析）
     */
    @RequestMapping("careerdetailbyid")
    public Result careerdetailbyid(Integer matchId) {
        CareerMatchResult matchResult = careerService.getMatchWithGapByMatchId(matchId);
        return matchResult != null ? Result.ok("查询成功").put("data", matchResult) : Result.error("数据不存在");
    }

    /**
     * 文件上传（保存到本地D:/upload目录）
     */
    @RequestMapping("uploadfile")
    public Result uploadfile(@RequestParam("file") MultipartFile file) {
        String fileName = careerService.uploadFile(file);
        return fileName != null ? Result.ok("上传成功").put("fileName", fileName) : Result.error("上传失败");
    }

    /**
     * 文件绑定（将上传的文件关联到对应匹配ID的差距分析）
     */
    @RequestMapping("bindfiletocareer")
    public Result bindfiletocareer(Integer matchId, String fileName) {
        String fileUrl = "/upload/" + fileName; // 拼接文件访问路径（和静态资源配置一致）
        boolean result = careerService.updateGapFileUrl(matchId, fileUrl);
        return result ? Result.ok("文件绑定成功") : Result.error("文件绑定失败");
    }

    @RequestMapping("careerskill")
    public Result careerskilllist(){
        //todo 登录校验
        List<Career> result=careerService.getAllCareerSkill();
        return Result.ok().put("data",result);
    }

    @RequestMapping("deletecareerbyid1")
    public Result deletecareerbyid1(int id){
        //todo 登录校验
        try {
            int result=careerService.deleteCareer(id);
            if(result>0){
                return Result.ok("删除成功");
            }
            return Result.error("删除失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @RequestMapping("deleteskillbyid1")
    public Result deleteskillbyid1(int id){
        //todo 登录校验
        try {
            int result=careerService.deleteSkill(id);
            if(result>0){
                return Result.ok("删除成功");
            }
            return Result.error("删除失败");
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    @RequestMapping("deletescareerkill")
    public Result deletescareerkill(int id){
        //todo 登录校验
        int result=careerService.deleteCareerSkill(id);
        if(result>0){
            return Result.ok("删除成功");
        }
        return Result.error("删除失败");
    }


    @RequestMapping(value = "addcareer1", method = RequestMethod.POST)
    public Result addcareer1(@RequestBody Map<String, Object> requestData){
        try {
            String career_name = (String) requestData.get("career_name");
            String industry = (String) requestData.get("industry");
            String description = (String) requestData.get("description");
            String salary_range = (String) requestData.get("salary_range");
            String demand_trend = (String) requestData.get("demand_trend");

            Career career = new Career();
            career.setCareer_name(career_name);
            career.setIndustry(industry);
            career.setDescription(description);
            career.setSalary_range(salary_range);
            career.setDemand_trend(demand_trend);

            int result = careerService.addCareer(career);
            if(result > 0){
                return Result.ok("添加成功");
            }
            return Result.error("添加失败");
        } catch (Exception e) {
            return Result.error("参数错误: " + e.getMessage());
        }
    }


    @PostMapping("addskill")
    public Result addskill(@RequestBody Skill skill){
        try {
            // 验证必填字段
            if (skill.getSkill_name() == null || skill.getSkill_name().trim().isEmpty()) {
                return Result.error("技能名称不能为空");
            }
            if (skill.getSkill_type() == null || skill.getSkill_type().trim().isEmpty()) {
                return Result.error("技能类型不能为空");
            }

            int result = careerService.addSkill(skill);
            if (result > 0) {
                return Result.ok("添加成功");
            }
            return Result.error("添加失败");
        } catch (Exception e) {
            return Result.error("添加失败: " + e.getMessage());
        }
    }

    @RequestMapping(value = "addscareerkill", method = RequestMethod.GET)
    public Result addcareerskill(String career_name,String salary_range,String industry,
                                 String discription1,String category,String skill_name, String description,String required_proficiency ){
        //todo
        Skill skill=new Skill();
        skill.setSkill_name(skill_name);
        skill.setDescription(description);
        skill.setCategory(category);
        Career  career=new Career();
        career.setCareer_name(career_name);
        career.setSalary_range(salary_range);
        career.setIndustry(industry);
        CareerSkill  careerSkill=new CareerSkill();
        careerSkill.setRequired_proficiency(required_proficiency);
        career.setSkill(skill);
        career.setDescription(discription1);
        career.setCareerSkill(careerSkill);
        int result=careerService.addCareerSkill(career);
        if(result>0){
            return Result.ok("添加成功");
        }
        return Result.error("添加失败");
    }

    //单独添加
    @RequestMapping(value = "addscareerkillPost", method = RequestMethod.POST)
    public Result addcareerskill1Post(@RequestBody Map<String, Object> requestData){
        try {
            Integer career_id = (Integer) requestData.get("career_id");
            Integer skill_id = (Integer) requestData.get("skill_id");
            Integer importance = (Integer) requestData.get("importance");
            String required_proficiency = (String) requestData.get("required_proficiency");

            CareerSkill careerSkill = new CareerSkill();
            careerSkill.setRequired_proficiency(required_proficiency);
            careerSkill.setCareer_id(career_id);
            careerSkill.setSkill_id(skill_id);
            careerSkill.setImportance(importance);
            int result = careerService.addCareerSkill1(careerSkill);
            if (result > 0) {
                return Result.ok("添加成功");
            }
            return Result.error("添加失败");
        } catch (Exception e) {
            return Result.error("添加失败：" + e.getMessage());
        }
    }

    // 保留GET方法支持，用于兼容性
    @RequestMapping(value = "addscareerkill1", method = RequestMethod.GET)
    public Result addcareerskill1Get(int career_id, int skill_id, int importance, String required_proficiency) {
        CareerSkill careerSkill = new CareerSkill();
        careerSkill.setRequired_proficiency(required_proficiency);
        careerSkill.setCareer_id(career_id);
        careerSkill.setSkill_id(skill_id);
        careerSkill.setImportance(importance);
        int result = careerService.addCareerSkill1(careerSkill);
        if (result > 0) {
            return Result.ok("添加成功");
        }
        return Result.error("添加失败");
    }

    @RequestMapping(value = "updatecareer", method = RequestMethod.POST)
    public Result updatecareer(@RequestBody Map<String, Object> requestData){
        try {
            Integer id = (Integer) requestData.get("id");
            String career_name = (String) requestData.get("career_name");
            String industry = (String) requestData.get("industry");
            String description = (String) requestData.get("description");
            String salary_range = (String) requestData.get("salary_range");
            String demand_trend = (String) requestData.get("demand_trend");

            Career1 career = new Career1();
            career.setId(id);
            career.setCareer_name(career_name);
            career.setIndustry(industry);
            career.setDescription(description);
            career.setSalary_range(salary_range);
            career.setDemand_trend(demand_trend);

            int result = careerService.updateCareer(career);
            if(result > 0){
                return Result.ok("更新成功");
            } else{
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            return Result.error("参数错误: " + e.getMessage());
        }
    }

    @PostMapping("updateskill")
    public Result updateskill(@RequestBody Skill skill){
        try {
            // 验证必填字段
            if (skill.getId() <= 0) {
                return Result.error("技能ID无效");
            }
            if (skill.getSkill_name() == null || skill.getSkill_name().trim().isEmpty()) {
                return Result.error("技能名称不能为空");
            }
            if (skill.getSkill_type() == null || skill.getSkill_type().trim().isEmpty()) {
                return Result.error("技能类型不能为空");
            }

            int result = careerService.updateSkill(skill);
            if (result > 0) {
                return Result.ok("更新成功");
            } else {
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    @RequestMapping(value = "updatecareerskill", method = RequestMethod.POST)
    public Result updateskillPost(@RequestBody Map<String, Object> requestData){
        try {
            CareerSkill careerSkill = new CareerSkill();
            careerSkill.setId((Integer) requestData.get("id"));
            careerSkill.setCareer_id((Integer) requestData.get("career_id"));
            careerSkill.setSkill_id((Integer) requestData.get("skill_id"));
            careerSkill.setImportance((Integer) requestData.get("importance"));
            careerSkill.setRequired_proficiency((String) requestData.get("required_proficiency"));

            int result = careerService.updateCareerSkill(careerSkill);
            if (result > 0) {
                return Result.ok("更新成功");
            } else {
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    // 保留GET方法支持，用于兼容性
    @RequestMapping(value = "updatecareerskill", method = RequestMethod.GET)
    public Result updateskillGet(CareerSkill careerSkill){
        int result=careerService.updateCareerSkill(careerSkill);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }

    @RequestMapping("careerlistbypage1")
    public Result personlistbypage1(int pageNum, int pageSize){
        PageInfo<Career1> careerList=careerService.getAllCareer1ByPage(pageNum,pageSize);
        return Result.ok().put("data", careerList);
    }

    @RequestMapping("skillistbypage")
    public Result skillistbypage(int pageNum, int pageSize){
        PageInfo<Skill> careerList=careerService.getAllSkillByPage(pageNum,pageSize);
        return Result.ok().put("data", careerList);
    }

    @RequestMapping("carrerskillbypage")
    public Result carrerskillbypage(int pageNum, int pageSize){
        PageInfo<Career> careerList=careerService.getAllCareerByPage(pageNum,pageSize);
        return Result.ok().put("data", careerList);
    }

    @RequestMapping(value = "careerlistbyname", method = RequestMethod.POST)
    public Result careerlistbyname(@RequestBody Map<String, String> requestData){
        String name = requestData.get("name");
        // 职业技能管理页面需要的搜索，返回职业技能关联数据
        List<Career> personList=careerService.searchCareerSkillByCareerName(name);
        return Result.ok().put("data", personList);
    }

    // 临时添加GET方法的支持，用于解决现有后端部署的兼容性问题
    @RequestMapping(value = "careerlistbyname", method = RequestMethod.GET)
    public Result careerlistbynameGet(@RequestParam String name){
        // 职业技能管理页面需要的搜索，返回职业技能关联数据
        List<Career> personList=careerService.searchCareerSkillByCareerName(name);
        return Result.ok().put("data", personList);
    }

    @RequestMapping("skilllistbyname")
    public Result skilllistbyname(String name){
        List<Skill> personList=careerService.searchSkillBySkill(name);
        return Result.ok().put("data", personList);
    }

    @RequestMapping("careerlistname")
    public Result careerlistname(String name){
        List<Career> personList=careerService.searchCareerByName(name);
        return Result.ok().put("data", personList);
    }

    @RequestMapping(value = "careerlistbyskill", method = RequestMethod.POST)
    public Result careerlistbyskill(@RequestBody Map<String, String> requestData){
        String skill = requestData.get("skill");
        // 职业技能管理页面需要的搜索，返回职业技能关联数据
        List<Career> personList=careerService.searchCareerSkillBySkillName(skill);
        return Result.ok().put("data", personList);
    }

    // 临时添加GET方法的支持，用于解决现有后端部署的兼容性问题
    @RequestMapping(value = "careerlistbyskill", method = RequestMethod.GET)
    public Result careerlistbyskillGet(@RequestParam String skill){
        // 职业技能管理页面需要的搜索，返回职业技能关联数据
        List<Career> personList=careerService.searchCareerSkillBySkillName(skill);
        return Result.ok().put("data", personList);
    }

    //多对多资源与技术
    //查
    @RequestMapping("resourcelistbypage")
    public Result resourcelistbypage(int pageNum, int pageSize){
        PageInfo<Resource> resourceList=careerService.getAllResourceByPage(pageNum,pageSize);
        return Result.ok().put("data", resourceList);
    }

    @RequestMapping("getresourcebypage")
    public Result getresourcebypage(int pageNum, int pageSize){
        PageInfo<Resource> resourceList=careerService.getSourceByPage(pageNum,pageSize);
        return Result.ok().put("data", resourceList);
    }

    @RequestMapping("resourcelistbyskillname")
    public Result resourcelistbyskillname(String name){
        List<Resource> resourceList=careerService.searchResourceBySkill(name);
        return Result.ok().put("data", resourceList);
    }

    @RequestMapping("getAllLearnbyname")
    public Result getAllLearnbyname(String name){
        List<Learn1> resourceList=careerService.getAllLearnbyname(name);
        return Result.ok().put("data", resourceList);
    }

    //增
    @RequestMapping("addsresourceskill")
    public Result addsresourceskill(String resource_name,String resource_type,String description,
                                 String cover_url,String resource_url,int upload_user_id,int status,
                                    String skill_name, String skill_type,String category,
                                    String descriptionSkill,String proficiency){
        //todo
        Resource resource=new Resource();
        resource.setResource_name(resource_name);
        resource.setResource_type(resource_type);
        resource.setDescription(description);
        resource.setCover_url(cover_url);
        resource.setResource_url(resource_url);
        resource.setUpload_user_id(upload_user_id);
        resource.setStatus(status);
        Skill skill=new Skill();
        skill.setSkill_name(skill_name);
        skill.setSkill_type(skill_type);
        skill.setCategory(category);
        skill.setDescription(descriptionSkill);
        skill.setProficiency(proficiency);
        resource.setSkill(skill);
        int result1=careerService.addSource(resource);
        if(result1>0){
            return Result.ok("添加成功");
        }
        return Result.error("添加失败");
    }

    //非关联添加
    @RequestMapping("addresourceskill1")
    public Result addresourceskill1(int resource_id,int skill_id){
        //todo

        ResourceSkill resourceSkill=new ResourceSkill();
        resourceSkill.setSkill_id(skill_id);
        resourceSkill.setResource_id(resource_id);
        int result=careerService.addResourceSkill(resourceSkill);
        if(result>0){
            return Result.ok("添加成功");
        }
        return Result.error("添加失败");
    }

    /**
     * 批量导入学习资源 CSV（插入 resource 表，不创建技能与关联）
     *
     * 支持表头：
     * - resource_name/resource_type/description/cover_url/resource_url
     * - 名称/类型/简介/链接（来自你整理的资源表）
     */
    @PostMapping("importResourcesCsv")
    public Result importResourcesCsv(@RequestPart("file") MultipartFile file,
                                     @RequestParam(value = "upload_user_id", required = false, defaultValue = "1") int uploadUserId,
                                     @RequestParam(value = "status", required = false, defaultValue = "1") int status) {
        if (file == null || file.isEmpty()) {
            return Result.error("CSV文件为空");
        }

        int inserted = 0;
        int skipped = 0;
        int failed = 0;

        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String headerLine = br.readLine();
            if (headerLine == null) return Result.error("CSV缺少表头");

            List<String> header = CsvLite.parseLine(headerLine);
            Map<String, Integer> idx = new HashMap<>();
            for (int i = 0; i < header.size(); i++) {
                idx.put(String.valueOf(header.get(i)).trim(), i);
            }

            // 兼容中英表头
            Integer nameI = firstIdx(idx, "resource_name", "名称", "name", "title");
            Integer typeI = firstIdx(idx, "resource_type", "类型", "type");
            Integer descI = firstIdx(idx, "description", "简介", "desc");
            Integer coverI = firstIdx(idx, "cover_url", "封面", "cover");
            Integer urlI = firstIdx(idx, "resource_url", "链接", "url", "link");

            if (nameI == null || urlI == null) {
                return Result.error("CSV表头至少需要包含：resource_name/resource_url（或：名称/链接）");
            }

            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    List<String> cols = CsvLite.parseLine(line);
                    String name = safeGet(cols, nameI);
                    String url = safeGet(cols, urlI);
                    if (name.isBlank() || url.isBlank()) {
                        skipped++;
                        continue;
                    }

                    // 去重：按 URL
                    if (careerService.countResourceByUrl(url) > 0) {
                        skipped++;
                        continue;
                    }

                    Resource r = new Resource();
                    r.setResource_name(name);
                    r.setResource_url(url);
                    r.setResource_type(typeI == null ? "学习资源" : blankAsDefault(safeGet(cols, typeI), "学习资源"));
                    r.setDescription(descI == null ? "" : safeGet(cols, descI));
                    r.setCover_url(coverI == null ? "" : safeGet(cols, coverI));
                    r.setUpload_user_id(uploadUserId);
                    r.setStatus(status);
                    r.setValidity_start(LocalDate.now().toString());
                    r.setValidity_end(LocalDate.now().plusYears(5).toString());

                    int rows = careerService.addResourceOnly(r);
                    if (rows > 0) inserted++;
                    else failed++;
                } catch (Exception rowErr) {
                    failed++;
                }
            }
        } catch (Exception e) {
            return Result.error("导入失败：" + e.getMessage());
        }

        return Result.ok().put("data", Map.of(
                "inserted", inserted,
                "skipped", skipped,
                "failed", failed
        ));
    }

    private static Integer firstIdx(Map<String, Integer> idx, String... keys) {
        for (String k : keys) {
            if (idx.containsKey(k)) return idx.get(k);
        }
        for (String k : keys) {
            String kk = k.replace(" ", "");
            for (Map.Entry<String, Integer> e : idx.entrySet()) {
                if (e.getKey() != null && e.getKey().replace(" ", "").equalsIgnoreCase(kk)) return e.getValue();
            }
        }
        return null;
    }

    private static String safeGet(List<String> cols, int i) {
        if (i < 0 || i >= cols.size()) return "";
        return String.valueOf(cols.get(i)).trim();
    }

    private static String blankAsDefault(String v, String def) {
        String s = v == null ? "" : v.trim();
        return s.isBlank() ? def : s;
    }

    //删
    @RequestMapping("deleteresourceskill")
    public Result deleteresourceskill(Integer skill_id,Integer resource_id){
        //todo 登录校验
        int result=careerService.deleteSourceSkill(skill_id,resource_id);
        if(result>0){
            return Result.ok("删除成功");
        }
        return Result.error("删除失败");
    }

    @Transactional
    @RequestMapping("deleteresource")
    public Result deleteresource(int id){
        //todo 登录校验
        int result=careerService.deleteSource(id);
        int result1=careerService.deleteBySource(id);

        if(result>0||result1>0){
            return Result.ok("删除成功");
        }
        return Result.error("删除失败");
    }


    //改--资源
    @RequestMapping("updateresource")
    public Result updateresource(Resource  resource){
        int result=careerService.updateSource(resource);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }

    @RequestMapping(value = "updateSourceSkill", method = RequestMethod.POST)
    public Result updateSourceSkillPost(@RequestBody Map<String, Object> requestData){
        try {
            Integer resource_id = (Integer) requestData.get("resource_id");
            Integer skill_id = (Integer) requestData.get("skill_id");
            Integer id = (Integer) requestData.get("id");

            ResourceSkill resourceSkill = new ResourceSkill();
            if (id != null) {
                resourceSkill.setId(id);
            }
            resourceSkill.setResource_id(resource_id);
            resourceSkill.setSkill_id(skill_id);

            int result = careerService.updateSourceSkill(resourceSkill);
            if(result > 0){
                return Result.ok("更新成功");
            }else{
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新失败：" + e.getMessage());
        }
    }

    // 保留GET方法支持，用于兼容性
    @RequestMapping(value = "updateSourceSkill", method = RequestMethod.GET)
    public Result updateSourceSkillGet(Integer id, Integer resource_id, Integer skill_id){
        ResourceSkill resourceSkill = new ResourceSkill();
        resourceSkill.setId(id);
        resourceSkill.setResource_id(resource_id);
        resourceSkill.setSkill_id(skill_id);

        int result = careerService.updateSourceSkill(resourceSkill);
        if(result > 0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }


    @RequestMapping("addlearn")
    public Result addlearn(Resource  resource){
        int result=careerService.addSource(resource);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }

    @RequestMapping("addlearn11")
    public Result addlearn11(Learn1 learn1){
        int result=careerService.addSource1(learn1);
        if(result>0){
            return Result.ok("更新成功");
        }else{
            return Result.error("更新失败");
        }
    }


    @RequestMapping("getAllLearnbypage")
    public Result getAllLearnbypage(int pageNum, int pageSize){
        PageInfo<Resource> resourceList=careerService.getAllLearnByPage(pageNum,pageSize);
        return Result.ok().put("data", resourceList);
    }

    // =====================================================================
    // 创新点3：AHP层次分析 + LLM语义增强 智能职业匹配接口
    // =====================================================================

    /**
     * 智能职业匹配（AHP权重 + LLM能力标签提取）
     *
     * @param userId          用户ID
     * @param careerType      职业类别（数据类/开发类/管理类/设计类/运营类/销售类/研究类）
     * @param careerId        目标职业ID（用于技能图谱多跳查询）
     * @param professionalScore 专业技能得分(0-100)
     * @param communicationScore 沟通协作得分(0-100)
     * @param learningScore   学习创新得分(0-100)
     * @param pressureScore   抗压执行得分(0-100)
     * @param logicScore      逻辑分析得分(0-100)
     * @param assessmentText  用户测评回答文本（用于LLM提取能力标签，可选）
     */
    @PostMapping("smartCareerMatch")
    public Result smartCareerMatch(
            @RequestParam Integer userId,
            @RequestParam String careerType,
            @RequestParam(defaultValue = "0") Integer careerId,
            @RequestParam(defaultValue = "60") Double professionalScore,
            @RequestParam(defaultValue = "60") Double communicationScore,
            @RequestParam(defaultValue = "60") Double learningScore,
            @RequestParam(defaultValue = "60") Double pressureScore,
            @RequestParam(defaultValue = "60") Double logicScore,
            @RequestParam(required = false) String assessmentText
    ) {
        try {
            double[] userScores = {professionalScore, communicationScore, learningScore, pressureScore, logicScore};
            boolean resumeMerged = false;
            double[] mergedScores = userScores;
            try {
                UserPortrait portrait = userMapper.getPortraitByUserId(userId);
                double[] resumeFive = AhpCareerHelper.tryExtractResumeAhpFiveFromUserPortrait(portrait);
                if (resumeFive != null) {
                    mergedScores = AhpCareerHelper.mergeAhpVectors(userScores, resumeFive, AhpCareerHelper.RESUME_MERGE_WEIGHT_WITH_MANUAL_DIMS);
                    resumeMerged = true;
                }
            } catch (Exception ignore) { /* 无画像或未建像 */ }

            // Step1: AHP权重计算（已并入简历 employmentAbilityScores→五维）
            java.math.BigDecimal ahpScore = ahpService.calcAhpMatchScore(careerType, mergedScores);

            // Step2: 生成AHP维度详情报告
            Map<String, Object> ahpReport = ahpService.generateAhpReport(careerType, mergedScores);

            // Step3: LLM语义提取能力标签（有测评文本时才调用）
            java.util.List<String> abilityTags = new java.util.ArrayList<>();
            if (assessmentText != null && !assessmentText.trim().isEmpty()) {
                abilityTags = ahpService.extractAbilityTags(assessmentText);
            }

            // Step4: 技能图谱相似度（有careerId时才计算多跳查询）
            double skillSimilarity = 0.0;
            java.math.BigDecimal hybridScore = ahpScore;
            if (careerId > 0) {
                skillSimilarity = ahpService.calcSkillSimilarity(abilityTags, careerId);
                hybridScore = ahpService.calcHybridMatchScore(careerType, mergedScores, abilityTags, careerId);
            }

            // 组装返回结果
            Map<String, Object> result = new java.util.LinkedHashMap<>();
            result.put("userId", userId);
            result.put("careerType", careerType);
            result.put("resumeAhpMerged", resumeMerged);
            result.put("ahpScore", ahpScore);
            result.put("hybridScore", hybridScore);
            result.put("abilityTags", abilityTags);
            result.put("skillSimilarity", java.math.BigDecimal.valueOf(skillSimilarity * 100).setScale(2, java.math.RoundingMode.HALF_UP));
            result.put("ahpReport", ahpReport);
            result.put("matchAlgorithm", careerId > 0
                ? "AHP加权得分×0.72 + 技能标签相似度×0.28"
                : "AHP层次分析法加权评分");

            return Result.ok("智能匹配成功").put("data", result);
        } catch (Exception e) {
            return Result.error("智能匹配失败：" + e.getMessage());
        }
    }

    /**
     * 获取AHP权重配置（用于前端展示权重矩阵）
     *
     * @param careerType 职业类别
     */
    @GetMapping("getAhpWeights")
    public Result getAhpWeights(@RequestParam(defaultValue = "默认") String careerType) {
        try {
            double[] weights = ahpService.getWeightsByCareerType(careerType);
            String[] dimNames = {"专业技能", "沟通协作", "学习创新", "抗压执行", "逻辑分析"};
            java.util.List<Map<String, Object>> weightList = new java.util.ArrayList<>();
            for (int i = 0; i < dimNames.length; i++) {
                Map<String, Object> dim = new java.util.LinkedHashMap<>();
                dim.put("dimension", dimNames[i]);
                dim.put("weight", weights[i]);
                dim.put("weightPercent", java.math.BigDecimal.valueOf(weights[i] * 100).setScale(1, java.math.RoundingMode.HALF_UP) + "%");
                weightList.add(dim);
            }
            return Result.ok().put("data", weightList).put("careerType", careerType);
        } catch (Exception e) {
            return Result.error("获取权重失败：" + e.getMessage());
        }
    }

}