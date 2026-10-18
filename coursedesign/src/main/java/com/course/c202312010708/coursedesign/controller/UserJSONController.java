package com.course.c202312010708.coursedesign.controller;

import lombok.extern.slf4j.Slf4j;

import com.course.c202312010708.coursedesign.mapper.CareerMatchResultMapper;
import com.course.c202312010708.coursedesign.model.CareerMatchResult;
import com.course.c202312010708.coursedesign.model.User;
import com.course.c202312010708.coursedesign.model.UserPortrait;
import com.course.c202312010708.coursedesign.service.BasicProfileGraphService;
import com.course.c202312010708.coursedesign.service.UserService;
import com.course.c202312010708.coursedesign.utils.JwtUtils;
import com.course.c202312010708.coursedesign.utils.Result;
import com.course.c202312010708.coursedesign.utils.RoleConstants;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


@CrossOrigin
@RestController
@Slf4j
public class UserJSONController {
    /** 画像 trait 含 skills、初测、测评嵌套 JSON，过小会导致截断后无法解析 targetCareer */
    private static final int MAX_PERSONALITY_TRAIT_LEN = 8000;
    private static final Logger log = LoggerFactory.getLogger(UserJSONController.class);

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    CareerMatchResultMapper careerMatchResultMapper;

//    查询
    @Autowired
    UserService userService;

    @Autowired
    BasicProfileGraphService basicProfileGraphService;

    @Autowired
    JwtUtils jwtUtils;

    @RequestMapping(value = "logincommit1", method = RequestMethod.POST)
    public Result logincommit(@RequestBody Map<String, String> loginData){
        try {
            String username = loginData.get("username");
            String password = loginData.get("password");

            User result = userService.login(username,password);
            if(result != null){
                return Result.ok(loginPayload(result));
            }
            return Result.error("用户名或密码错误");
        } catch (Exception e) {
            return Result.error("登录失败: " + e.getMessage());
        }
    }

    // 临时添加GET方法的支持，用于解决现有后端部署的兼容性问题
    @RequestMapping(value = "logincommit2", method = RequestMethod.GET)
    public Result logincommitGet(@RequestParam String username, @RequestParam String password){
        try {
            User result = userService.login(username,password);
            if(result != null){
                return Result.ok(loginPayload(result));
            }
            return Result.error("用户名或密码错误");
        } catch (Exception e) {
            return Result.error("登录失败: " + e.getMessage());
        }
    }

    /** 登录成功返回：用户字段 + token（密码不落库到 JSON） */
    private Map<String, Object> loginPayload(User result) {
        String token = jwtUtils.generateToken(result.getUsername(), result.getRole(), result.getUser_id());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("user_id", result.getUser_id());
        data.put("username", result.getUsername());
        data.put("email", result.getEmail());
        data.put("age", result.getAge());
        data.put("avatar", result.getAvatar());
        data.put("role", result.getRole());
        data.put("status", result.getStatus());
        data.put("created_at", result.getCreated_at());
        data.put("token", token);
        return data;
    }

    @RequestMapping("getuserdetailbyusername")
    public Result getuserdetailbyusername(String username){
        //todo 登录校验
        User result=userService.getUserDetailByUserName(username);
        return Result.ok().put("data", result);
    }

    @RequestMapping("getuserportraitbyusername")
    public Result getuserportraitbyusername(String username){
        try {
            if (username == null || username.trim().isEmpty()) {
                return Result.error("用户名不能为空");
            }
            User result = userService.getUserPortraitByUserName(username.trim());
            return Result.ok().put("data", result);
        } catch (Exception e) {
            log.error("getuserportraitbyusername failed, username={}", username, e);
            return Result.error("获取个人画像失败: " + e.getMessage());
        }
    }

    @RequestMapping("getusereportbyusername")
    public Result getusereportbyusername(String username){
        try {
            if (username == null || username.trim().isEmpty()) {
                return Result.error("用户名不能为空");
            }
            User result = userService.getUserReportByUserName(username.trim());
            return Result.ok().put("data", result);
        } catch (Exception e) {
            log.error("getusereportbyusername failed, username={}", username, e);
            return Result.error("获取测评结果失败: " + e.getMessage());
        }
    }

    @RequestMapping("getuserlearnbyusername")
    public Result getuserlearnbyusername(String username){
        //todo 登录校验
        User result=userService.getUserLearnByUserName(username);
        return Result.ok().put("data", result);
    }

    @RequestMapping("getusercareerbyusername")
    public Result getusercareerbyusername(String username){
        //todo 登录校验
        List<User> result=userService.searchUserCareerByName(username);
        return Result.ok().put("data", result);
    }

    @RequestMapping("getuserplandetailbyname")
    public Result getuserplandetailbyname(String username){
        //todo 登录校验
        List<User> result=userService.searchUserPlanDetailByName(username);
        return Result.ok().put("data", result);
    }

    @RequestMapping("searchskillgapByid")
    public Result searchskillgapByid(int match_id) {
        //todo 登录校验
        List<com.course.c202312010708.coursedesign.model.UserCareer> result = userService.searchskillgapByid(match_id);
        return Result.ok().put("data", result);
    }

    /**
     * 技能差距解析：先按 match_id 查；若无数据则按「用户 + 岗位名」在 career_match_result 中匹配 top1_job 再查（对齐 AI 报告写入链路）。
     */
    @RequestMapping("searchskillgapResolve")
    public Result searchskillgapResolve(
            @org.springframework.web.bind.annotation.RequestParam String username,
            @org.springframework.web.bind.annotation.RequestParam int match_id,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String career_name) {
        try {
            com.course.c202312010708.coursedesign.model.User u = userService.getUserByUserName(username);
            if (u == null) {
                return Result.error("用户不存在");
            }
            String job = career_name != null ? career_name.trim() : "";
            List<com.course.c202312010708.coursedesign.model.UserCareer> result =
                    userService.searchSkillGapsWithFallback(match_id, u.getUser_id(), job);
            return Result.ok().put("data", result);
        } catch (Exception e) {
            return Result.error("解析技能差距失败: " + e.getMessage());
        }
    }


    @RequestMapping("userlist")
    public Result userlist(){
        //todo 登录校验
        List<User> result=userService.getAllUsers();
        return Result.ok().put("data",result);
    }

    @RequestMapping("selectDetail")
    public Result selectDetail(int pageNum, int pageSize){
        PageInfo<User> personList=userService.getDetailByPage(pageNum,pageSize);
        return Result.ok().put("data", personList);
    }
    @RequestMapping("selectDetailbyname")
    public Result selectDetailbyname(String name){
        List<User> personList=userService.selectDetailbyname(name);
        return Result.ok().put("data", personList);
    }

//    分页
    @RequestMapping("userlistbypage")
    public Result userlistbypage(int pageNum, int pageSize){
        PageInfo<User> personList=userService.getAllUserByPage(pageNum,pageSize);
        return Result.ok().put("data", personList);
    }

//    添加
    @RequestMapping("adduser")
    public Result adduser(String username,String password,String email,
                          int age,String avatar,String development_suggestion,
                          int ability_score,String comprehensive_analysis,
                          String personality_trait){
        //todo 登录校验
        UserPortrait userPortrait=new UserPortrait();
        userPortrait.setAbility_score(ability_score);
        userPortrait.setDevelopment_suggestion(development_suggestion);
        userPortrait.setPersonality_trait(personality_trait);
        userPortrait.setComprehensive_analysis(comprehensive_analysis);

        User user=new User();
        user.setAvatar(avatar);
        user.setUsername(username);
        user.setPassword(password);
        user.setEmail(email);
        user.setAge(age);
        user.setPortrait(userPortrait);

        boolean result=userService.addUserAndPortrait(user);
        if(result==true){
            return  Result.ok("添加成功");
        }
        return Result.error("添加失败");

    }



    @PostMapping("register")
    public Result register(@RequestParam String username, @RequestParam String password, @RequestParam(required = false, defaultValue = "") String email, @RequestParam(required = false, defaultValue = "0") Integer age) {
        try {
            if (username == null || username.trim().isEmpty()) return Result.error("用户名不能为空");
            if (password == null || password.trim().isEmpty()) return Result.error("密码不能为空");
            username = username.trim();
            password = password.trim();
            email = email == null ? "" : email.trim();
            if (email.isEmpty()) email = null;

            log.info("[register] username=" + username + ", email=" + email + ", age=" + age);
            User existing = userService.getUserByUserName(username);
            log.info("[register] existing=" + (existing == null ? "null" : (existing.getUser_id() + ":" + existing.getUsername())));
            if (existing != null) {
                return Result.error("用户名已存在，请换一个用户名");
            }

            User user = new User();
            user.setUsername(username);
            user.setPassword(password);
            user.setEmail(email);
            user.setAge(age);
            int result = userService.addUser(user);
            log.info("[register] insert result=" + result + ", newId=" + user.getUser_id());
            if (result > 0) {
                return Result.ok("注册成功");
            }
            return Result.error("注册失败");
        } catch (org.springframework.dao.DuplicateKeyException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            log.info("[register] duplicate error=" + msg);
            if (msg.contains("username")) {
                return Result.error("用户名已存在，请换一个用户名");
            } else if (msg.contains("email")) {
                return Result.error("该邮箱已被注册，请换一个邮箱或留空");
            } else if (msg.contains("avatar")) {
                return Result.error("注册失败，请联系管理员");
            }
            return Result.error("注册失败，信息重复: " + msg.substring(0, Math.min(msg.length(), 100)));
        } catch (Exception e) {
            return Result.error("注册失败: " + e.getMessage());
        }
    }

//删除
    @RequestMapping("deleteuserbyid")
    public Result deleteuserbyid(int user_id){
        User u = userService.getUserById(user_id);
        if (u == null) {
            return Result.error("用户不存在");
        }
        if (RoleConstants.isAdminRole(u.getRole())) {
            return Result.error("不能删除管理员账号");
        }
        boolean result=userService.deleteUserAndPortrait(user_id);
        if(result){
            return Result.ok("删除成功");
        }
        return Result.error("删除失败");
    }

//    修改
@RequestMapping("updateUserAndPortrait")
public Result updateUserAndPortrait(int user_id, String username, String password, String email,
                                    Integer age, String avatar, String development_suggestion,  // age改为Integer
                                    Integer ability_score, String comprehensive_analysis,       // ability_score改为Integer
                                    String personality_trait) {
    // 创建用户对象
    User user = new User();
    user.setUser_id(user_id);
    if (username != null) user.setUsername(username);
    if (password != null) user.setPassword(password);
    if (email != null) user.setEmail(email);
    if (age != null) user.setAge(age);
    if (avatar != null) user.setAvatar(avatar);

    // 创建画像对象
    UserPortrait portrait = new UserPortrait();
    if (ability_score != null) portrait.setAbility_score(ability_score);
    if (development_suggestion != null) portrait.setDevelopment_suggestion(development_suggestion);
    if (personality_trait != null) portrait.setPersonality_trait(personality_trait);
    if (comprehensive_analysis != null) portrait.setComprehensive_analysis(comprehensive_analysis);

    boolean result = userService.updateUserAndPortrait(user, portrait);
    return result ? Result.ok("更新成功") : Result.error("更新失败");
}

/**
 * 更新用户画像 - 支持JSON格式提交
 */
@RequestMapping(value = "updateUserAndPortrait", method = RequestMethod.POST)
public Result updateUserAndPortraitPost(@RequestBody Map<String, Object> requestData) {
    try {
        Integer user_id = requestData.get("user_id") == null ? null : Integer.valueOf(String.valueOf(requestData.get("user_id")));
        Integer ability_score = requestData.get("ability_score") == null ? null : Integer.valueOf(String.valueOf(requestData.get("ability_score")));
        String personality_trait = coercePortraitTextField(requestData.get("personality_trait"));
        String development_suggestion = coercePortraitTextField(requestData.get("development_suggestion"));
        String comprehensive_analysis = coercePortraitTextField(requestData.get("comprehensive_analysis"));

        if (user_id == null) {
            return Result.error("用户ID不能为空");
        }

        Map<String, Object> traitMap = new java.util.LinkedHashMap<>();
        if (personality_trait != null && !personality_trait.trim().isEmpty()) {
            try {
                traitMap = objectMapper.readValue(personality_trait, new TypeReference<Map<String, Object>>() {});
            } catch (Exception ignored) {
            }
        }
        mergeBasicProfileField(traitMap, requestData, "career_type", "quickCareerType");
        mergeBasicProfileField(traitMap, requestData, "target_career", "targetCareer");
        mergeBasicProfileField(traitMap, requestData, "target_city", "targetCity");
        mergeBasicProfileField(traitMap, requestData, "major", "major");
        mergeBasicProfileField(traitMap, requestData, "education_level", "education");
        mergeBasicProfileField(traitMap, requestData, "weekly_hours", "weeklyHours");
        mergeSkillsField(traitMap, requestData.get("user_skills"));
        compactTraitMap(traitMap);
        if (!traitMap.isEmpty()) {
            personality_trait = objectMapper.writeValueAsString(traitMap);
            if (personality_trait.length() > MAX_PERSONALITY_TRAIT_LEN) {
                personality_trait = personality_trait.substring(0, MAX_PERSONALITY_TRAIT_LEN);
            }
        }

        User user = new User();
        user.setUser_id(user_id);

        UserPortrait portrait = new UserPortrait();
        portrait.setUser_id(user_id);
        if (ability_score != null) portrait.setAbility_score(ability_score);
        if (development_suggestion != null) portrait.setDevelopment_suggestion(development_suggestion);
        if (personality_trait != null) portrait.setPersonality_trait(personality_trait);
        if (comprehensive_analysis != null) portrait.setComprehensive_analysis(comprehensive_analysis);

        boolean result = userService.updateUserAndPortrait(user, portrait);
        return result ? Result.ok("用户画像更新成功") : Result.error("用户画像更新失败");
    } catch (Exception e) {
        return Result.error("更新用户画像失败: " + e.getMessage());
    }
}

/** 请求体里画像大字段既可能是 String 也可能是 Map（反序列化差异），避免 (String) 强转失败导致整笔更新失败 */
private String coercePortraitTextField(Object value) {
    if (value == null) {
        return null;
    }
    if (value instanceof String) {
        return (String) value;
    }
    try {
        return objectMapper.writeValueAsString(value);
    } catch (Exception e) {
        log.warn("coercePortraitTextField failed: {}", e.toString());
        return null;
    }
}

private void mergeBasicProfileField(Map<String, Object> traitMap, Map<String, Object> requestData, String requestKey, String traitKey) {
    Object value = requestData.get(requestKey);
    if (value == null) return;
    String text = String.valueOf(value).trim();
    if (!text.isEmpty()) traitMap.put(traitKey, value);
}

private void mergeSkillsField(Map<String, Object> traitMap, Object value) {
    if (value == null) return;
    java.util.List<String> skills = new java.util.ArrayList<>();
    if (value instanceof java.util.List<?>) {
        for (Object item : (java.util.List<?>) value) {
            String text = item == null ? "" : String.valueOf(item).trim();
            if (!text.isEmpty()) skills.add(text);
        }
    } else {
        String[] parts = String.valueOf(value).split("[,，]");
        for (String part : parts) {
            String text = part == null ? "" : part.trim();
            if (!text.isEmpty()) skills.add(text);
        }
    }
    if (!skills.isEmpty()) traitMap.put("userSkills", skills);
}

private void compactTraitMap(Map<String, Object> traitMap) {
    if (traitMap == null || traitMap.isEmpty()) return;
    java.util.List<String> allowKeys = java.util.Arrays.asList(
            "quickCareerType", "careerType", "targetCareer", "targetCity",
            "major", "education", "weeklyHours", "userSkills"
    );
    traitMap.keySet().removeIf(k -> !allowKeys.contains(k));

    for (String k : java.util.Arrays.asList("quickCareerType", "careerType", "targetCareer", "targetCity", "major", "education")) {
        Object v = traitMap.get(k);
        if (v != null) {
            String s = String.valueOf(v).trim();
            if (s.length() > 64) s = s.substring(0, 64);
            traitMap.put(k, s);
        }
    }

    Object skillsObj = traitMap.get("userSkills");
    if (skillsObj instanceof java.util.List<?>) {
        java.util.List<String> compact = new java.util.ArrayList<>();
        for (Object item : (java.util.List<?>) skillsObj) {
            String s = item == null ? "" : String.valueOf(item).trim();
            if (!s.isEmpty()) {
                compact.add(s.length() > 20 ? s.substring(0, 20) : s);
            }
            if (compact.size() >= 20) break;
        }
        traitMap.put("userSkills", compact);
    }
}


//    按名字查询
    @RequestMapping("userlistbyname")
    public Result userlistbyname(String name){
        List<User> userList=userService.searchUsersByUserName(name);
        return Result.ok().put("data", userList);
    }

    //根据id获得所有信息
    @RequestMapping("userdetailbyid")
    public Result userdetailbyid(int id){
        User user=userService.selectUserAllInfo(id);
        return Result.ok().put("data", user);
    }

    // 切换用户状态 (禁用/启用)
    @RequestMapping(value = "toggleUserStatus", method = RequestMethod.POST)
    public Result toggleUserStatus(@RequestBody Map<String, Object> requestData) {
        try {
            Integer user_id = (Integer) requestData.get("user_id");
            Integer status = (Integer) requestData.get("status");

            if (user_id == null || status == null) {
                return Result.error("参数不完整");
            }

            User target = userService.getUserById(user_id);
            if (target != null && RoleConstants.isAdminRole(target.getRole()) && status != null && status == 0) {
                return Result.error("不可禁用管理员账号");
            }

            boolean result = userService.updateUserStatus(user_id, status);
            if (result) {
                return Result.ok("用户状态更新成功");
            } else {
                return Result.error("用户状态更新失败");
            }
        } catch (Exception e) {
            return Result.error("更新用户状态失败: " + e.getMessage());
        }
    }

    // 初始化用户状态（为所有status为null的用户设置默认状态1）
    @RequestMapping(value = "initUserStatus", method = RequestMethod.GET)
    public Result initUserStatus() {
        try {
            int count = userService.setDefaultStatusForNullUsers();
            return Result.ok("成功初始化" + count + "个用户的状态");
        } catch (Exception e) {
            return Result.error("初始化用户状态失败: " + e.getMessage());
        }
    }

//    @RequestMapping("detaillist")
//    public Result detaillist(int id){
//        //todo 登录校验
//        User result=userService.selectUserAllInfo(id);
//        return Result.ok().put( User);
//    }

    // ====================== 用户管理 CRUD 功能 ======================

    /**
     * 新增用户（简化版）- 使用JSON格式
     */
    @RequestMapping(value = "addUser", method = RequestMethod.POST)
    public Result addUser(@RequestBody Map<String, Object> requestData) {
        try {
            String username = (String) requestData.get("username");
            String password = (String) requestData.get("password");
            String email = (String) requestData.get("email");
            Integer age = (Integer) requestData.get("age");
            String avatar = (String) requestData.getOrDefault("avatar", "/avatars/default.png");
            String role = (String) requestData.getOrDefault("role", "普通用户");

            // 基本参数验证
            if (username == null || username.trim().isEmpty()) {
                return Result.error("用户名不能为空");
            }
            if (password == null || password.trim().isEmpty()) {
                return Result.error("密码不能为空");
            }

            // 检查用户名是否已存在
            User existingUser = userService.getUserByUserName(username);
            if (existingUser != null) {
                return Result.error("用户名已存在");
            }

            User user = new User();
            user.setUsername(username.trim());
            user.setPassword(password.trim());
            user.setEmail(email != null ? email.trim() : "");
            user.setAge(age != null ? age : 0);
            user.setAvatar(avatar);
            user.setRole(role);

            int result = userService.addUser(user);
            if (result > 0) {
                return Result.ok("用户添加成功");
            }
            return Result.error("用户添加失败");
        } catch (Exception e) {
            return Result.error("添加用户失败: " + e.getMessage());
        }
    }

    /**
     * 删除用户（根据ID）
     */
    @RequestMapping(value = "deleteUser", method = RequestMethod.POST)
    public Result deleteUser(@RequestBody Map<String, Object> requestData) {
        try {
            Integer userId = (Integer) requestData.get("user_id");

            if (userId == null) {
                return Result.error("用户ID不能为空");
            }

            // 防止删除系统管理员或ID小于等于0的用户
            if (userId <= 0) {
                return Result.error("无效的用户ID");
            }

            // 检查用户是否存在
            User user = userService.getUserById(userId);
            if (user == null) {
                return Result.error("用户不存在");
            }
            if (RoleConstants.isAdminRole(user.getRole())) {
                return Result.error("不能删除管理员账号");
            }

            boolean result = userService.forceDeleteUser(userId);
            if (result) {
                return Result.ok("用户账号及其所有相关数据删除成功");
            }
            return Result.error("用户删除失败");
        } catch (Exception e) {
            return Result.error("删除用户失败: " + e.getMessage());
        }
    }

    /**
     * 更新用户信息
     */
    @RequestMapping(value = "updateUser", method = RequestMethod.POST)
    public Result updateUser(@RequestBody Map<String, Object> requestData) {
        try {
            Integer userId = (Integer) requestData.get("user_id");
            String username = (String) requestData.get("username");
            String password = (String) requestData.get("password");
            String email = (String) requestData.get("email");
            Integer age = (Integer) requestData.get("age");
            String avatar = (String) requestData.get("avatar");
            String role = (String) requestData.get("role");

            if (userId == null) {
                return Result.error("用户ID不能为空");
            }

            // 检查用户是否存在
            User existingUser = userService.getUserById(userId);
            if (existingUser == null) {
                return Result.error("用户不存在");
            }

            // 如果修改用户名，检查新用户名是否已被其他用户使用
            if (username != null && !username.trim().equals(existingUser.getUsername())) {
                User userWithSameName = userService.getUserByUserName(username.trim());
                if (userWithSameName != null && userWithSameName.getUser_id() != userId) {
                    return Result.error("用户名已被其他用户使用");
                }
            }

            User user = new User();
            user.setUser_id(userId);
            if (username != null) user.setUsername(username.trim());
            if (password != null && !password.trim().isEmpty()) user.setPassword(password.trim());
            if (email != null) user.setEmail(email.trim());
            if (age != null) user.setAge(age);
            if (avatar != null) user.setAvatar(avatar);
            if (role != null) user.setRole(role);

            boolean result = userService.updateUser(user);
            if (result) {
                return Result.ok("用户更新成功");
            }
            return Result.error("用户更新失败");
        } catch (Exception e) {
            return Result.error("更新用户失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID查询用户详情
     */
    @RequestMapping(value = "getUserById", method = RequestMethod.GET)
    public Result getUserById(@RequestParam Integer user_id) {
        try {
            if (user_id == null) {
                return Result.error("用户ID不能为空");
            }

            User user = userService.selectUserAllInfo(user_id);
            if (user == null) {
                return Result.error("用户不存在");
            }

            return Result.ok().put("data", user);
        } catch (Exception e) {
            return Result.error("查询用户失败: " + e.getMessage());
        }
    }

    /**
     * 分页查询用户列表（带搜索功能）
     */
    @RequestMapping(value = "getUserList", method = RequestMethod.GET)
    public Result getUserList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String searchKeyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        try {
            String kw = searchKeyword != null && !searchKeyword.trim().isEmpty() ? searchKeyword.trim() : null;
            String r = role != null && !role.trim().isEmpty() ? role.trim() : null;
            PageInfo<User> userList = userService.getUsersByPageWithFilters(kw, r, status, pageNum, pageSize);

            return Result.ok().put("data", userList);
        } catch (Exception e) {
            return Result.error("获取用户列表失败: " + e.getMessage());
        }
    }

    /**
     * 批量删除用户
     */
    @RequestMapping(value = "batchDeleteUsers", method = RequestMethod.POST)
    public Result batchDeleteUsers(@RequestBody Map<String, Object> requestData) {
        try {
            @SuppressWarnings("unchecked")
            List<Integer> userIds = (List<Integer>) requestData.get("user_ids");

            if (userIds == null || userIds.isEmpty()) {
                return Result.error("请选择要删除的用户");
            }

            int successCount = 0;
            int failCount = 0;

            for (Integer userId : userIds) {
                try {
                    if (userId != null && userId > 0) {
                        User user = userService.getUserById(userId);
                        if (user != null) {
                            if (RoleConstants.isAdminRole(user.getRole())) {
                                failCount++;
                                continue;
                            }
                            if (userService.forceDeleteUser(userId)) {
                                successCount++;
                            } else {
                                failCount++;
                            }
                        } else {
                            failCount++;
                        }
                    } else {
                        failCount++;
                    }
                } catch (Exception e) {
                    failCount++;
                }
            }

            String message = String.format("批量删除完成：成功 %d 个，失败 %d 个", successCount, failCount);
            if (failCount == 0) {
                return Result.ok(message);
            } else if (successCount > 0) {
                return Result.ok(message);
            } else {
                return Result.error("批量删除失败");
            }
        } catch (Exception e) {
            return Result.error("批量删除用户失败: " + e.getMessage());
        }
    }

    /**
     * 删除用户画像（保留用户账号）
     */
    @RequestMapping(value = "deleteUserPortrait", method = RequestMethod.POST)
    public Result deleteUserPortrait(@RequestBody Map<String, Object> requestData) {
        try {
            Integer user_id = (Integer) requestData.get("user_id");

            if (user_id == null) {
                return Result.error("用户ID不能为空");
            }

            // 检查用户是否存在
            User user = userService.selectUserAllInfo(user_id);
            if (user == null) {
                return Result.error("用户不存在");
            }

            // 检查用户是否有画像
            if (user.getPortrait() == null) {
                return Result.error("该用户没有画像数据");
            }

            // 删除用户画像
            boolean result = userService.deleteUserPortrait(user_id);
            if (result) {
                return Result.ok("用户画像删除成功，用户账号保留");
            } else {
                return Result.error("用户画像删除失败");
            }
        } catch (Exception e) {
            return Result.error("删除用户画像失败: " + e.getMessage()); // end deleteUserPortrait -- DONE
        }
    }


    /** 根据用户名查询测评生成的职业匹配结果 */
    @org.springframework.web.bind.annotation.RequestMapping(value = "getCareerMatchByUsername", method = org.springframework.web.bind.annotation.RequestMethod.GET)
    public Result getCareerMatchByUsername(@org.springframework.web.bind.annotation.RequestParam String username) {
        try {
            com.course.c202312010708.coursedesign.model.User user = userService.getUserByUserName(username);
            if (user == null) return Result.error("用户不存在");
            java.util.List<com.course.c202312010708.coursedesign.model.CareerMatchResult> list = careerMatchResultMapper.getCareerMatchByUserId(user.getUser_id());
            return Result.ok().put("data", list);
        } catch (Exception e) {
            return Result.error("查询职业匹配失败: " + e.getMessage());
        }
    }

    /** 更新职业收藏状态 */
    @org.springframework.web.bind.annotation.RequestMapping(value = "updateCareerFavorite", method = org.springframework.web.bind.annotation.RequestMethod.POST)
    public Result updateCareerFavorite(@RequestBody Map<String, Object> body) {
        try {
            Integer matchId = body.get("matchId") == null ? null : Integer.valueOf(String.valueOf(body.get("matchId")));
            Integer isFavorite = body.get("isFavorite") == null ? null : Integer.valueOf(String.valueOf(body.get("isFavorite")));
            if (matchId == null || isFavorite == null) return Result.error("参数不完整");
            int rows = careerMatchResultMapper.updateFavoriteStatus(matchId, isFavorite);
            return rows > 0 ? Result.ok("收藏状态更新成功") : Result.error("更新失败，matchId不存在");
        } catch (Exception e) {
            return Result.error("更新收藏状态失败: " + e.getMessage());
        }
    }

    @RequestMapping(value = "updateUserDetail", method = RequestMethod.POST)
    public Result updateUserDetail(@RequestBody Map<String, Object> requestData) {
        try {
            Integer userId = requestData.get("user_id") == null ? null : Integer.valueOf(String.valueOf(requestData.get("user_id")));
            if (userId == null) return Result.error("用户ID不能为空");

            String roleType = (String) requestData.get("role_type");
            if (roleType == null || roleType.trim().isEmpty()) roleType = "用户";
            String educationBackground = (String) requestData.get("education_background");
            if (educationBackground == null || educationBackground.trim().isEmpty()) educationBackground = "未填写";
            String internshipExperience = (String) requestData.get("internship_experience");
            String professionalCert = (String) requestData.get("professional_cert");
            String industryPreference = (String) requestData.get("industry_preference");
            if (industryPreference == null || industryPreference.trim().isEmpty()) industryPreference = "未填写";

            com.course.c202312010708.coursedesign.model.UserDetail detail = new com.course.c202312010708.coursedesign.model.UserDetail();
            detail.setU_id(userId);
            detail.setRole_type(roleType);
            detail.setEducation_background(educationBackground);
            detail.setInternship_experience(internshipExperience);
            detail.setProfessional_cert(professionalCert);
            detail.setIndustry_preference(industryPreference);

            boolean result = userService.upsertUserDetail(detail);
            if (!result) return Result.error("更新失败");

            Boolean generatePortrait = requestData.get("generate_graph_portrait") == null ? Boolean.TRUE : Boolean.valueOf(String.valueOf(requestData.get("generate_graph_portrait")));
            if (!generatePortrait) return Result.ok("更新成功");

            Map<String, Object> portraitResult = basicProfileGraphService.generatePortraitFromBasicInfo(userId);
            Object code = portraitResult.get("code");
            if (code != null && String.valueOf(code).equals("0")) {
                return Result.ok("更新成功，并已生成图谱初步画像").put("portrait", portraitResult.get("data"));
            }
            return Result.ok("基本信息已保存，待补全画像必填项后可生成图谱画像").put("portrait", portraitResult);
        } catch (Exception e) {
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    @GetMapping("getUserGraphPortrait")
    public Result getUserGraphPortrait(@RequestParam Integer user_id) {
        try {
            Map<String, Object> result = basicProfileGraphService.getUserGraphPortrait(user_id);
            Object code = result.get("code");
            if (code != null && String.valueOf(code).equals("0")) {
                return Result.ok().put("data", result.get("data"));
            }
            return Result.error(String.valueOf(result.getOrDefault("msg", "获取画像失败")));
        } catch (Exception e) {
            return Result.error("获取画像失败: " + e.getMessage());
        }
    }

    @GetMapping("getAssessmentContextByUserId")
    public Result getAssessmentContextByUserId(@RequestParam Integer user_id) {
        try {
            Map<String, Object> result = basicProfileGraphService.buildAssessmentContext(user_id);
            return Result.ok().put("data", result);
        } catch (Exception e) {
            return Result.error("获取测评上下文失败: " + e.getMessage());
        }
    }

}
