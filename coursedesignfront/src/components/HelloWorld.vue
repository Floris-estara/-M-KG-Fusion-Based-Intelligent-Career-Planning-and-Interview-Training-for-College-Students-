<template>
  <el-row justify="center">
    <el-col :span="12">
      <el-input v-model="name" placeholder="请输入用户姓名"></el-input>
    </el-col>
    <el-col :span="6">
      <el-button type="primary" @click="searchbyname">搜索</el-button>
    </el-col>
  </el-row>
  
  <el-button type="primary" @click="addplan">增加学习计划</el-button>
  <el-dialog v-model="dialogVisible" title="编辑学习计划" width="500" :before-close="handleClose">
    <el-form :model="addform" label-width="auto" style="max-width: 600px">
      <el-form-item label="id">
        <el-input v-model="addform.id" disabled />
      </el-form-item>
      <el-form-item label="用户id">
        <el-input v-model="addform.user_id" />
      </el-form-item>
      <el-form-item label="职业id">
        <el-input v-model="addform.career_id" />
      </el-form-item>
      <el-form-item label="计划名">
        <el-input v-model="addform.plan_name" />
      </el-form-item>
      <el-form-item label="学习进展">
        <el-input v-model="addform.progress" />
      </el-form-item>
      <el-form-item label="学习状态">
        <el-input v-model="addform.status" />
      </el-form-item>
      <el-form-item label="开始时间" required>
        <el-date-picker
          v-model="addform.start_time"
          type="datetime"
          placeholder="请选择开始时间"
          style="width: 100%;"
        />
      </el-form-item>
      <el-form-item label="结束时间" required>
        <el-date-picker
          v-model="addform.end_time"
          type="datetime"
          placeholder="请选择结束时间"
          style="width: 100%;"
          :disabled-date="(date) => {
            if (!addform.start_time) return false;
            return date < new Date(addform.start_time);
          }"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="updatelearnplan">确认</el-button>
      </div>
    </template>
  </el-dialog>

  <el-table :data="planlist" style="width: 100%">
    <el-table-column prop="user_id" label="用户id" width="90" align="center" />
    <el-table-column prop="username" label="用户名" />
    <el-table-column prop="email" label="邮箱" />
    <el-table-column prop="age" label="年龄" />
    <el-table-column prop="password" label="密码" />
    <el-table-column prop="detail.role_type" label="角色" />
    <el-table-column prop="detail.education_background" label="教育背景" />
    <el-table-column prop="detail.internship_experience" label="实习经历" />
    <el-table-column prop="detail.professional_cert" label="文凭"/>
	<el-table-column prop="detail.industry_preference" label="所在行业"/>
	<el-table-column prop="detail.personality_trait" label="个人性格"/>
	<el-table-column prop="detail.development_suggestion" label="职业建议"/>
	<el-table-column prop="detail.comprehensive_analysis" label="职业分析"/>
      
    <el-table-column label="操作">
      <template #default="scope">
        <el-button size="small" @click="handleEdit(scope.row)">编辑</el-button>
        <el-button size="small" type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
      </template>
    </el-table-column>
  </el-table>
  <el-pagination
    background
    layout="prev, pager, next, sizes, total"
    :total="total"
    :page-size="pageSize"
    :current-page="currentPage"
    @size-change="handleSizeChange"
    @current-change="handleCurrentChange"
    style="margin-top: 20px; text-align: center;"
  />
</template>

<script setup>
import axios from 'axios';
import { ref, onMounted, reactive } from 'vue';
import { ElMessage } from 'element-plus';

onMounted(() => {
  getdata()
})
const planlist = ref([]) // 修复：初始化为空数组
const total = ref(0)
const pageSize = ref(10) // 建议调整为合理的每页条数，如10
const currentPage = ref(1)

const name = ref('')
function searchbyname() {
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/planlistbyname',
    params: {
      name: name.value
    }
  }).then(res => {
    planlist.value = res.data.data || []
  }).catch(err => {
    console.error('获取数据失败:', err)
  })
}

function getdata() {
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/selectDetail',
    params: {
      pageNum: currentPage.value,
      pageSize: pageSize.value
    }
  }).then(res => {
    planlist.value = res.data.data.list || []
    total.value = res.data.data.total || 0
  }).catch(err => {
    console.error('获取数据失败:', err)
    ElMessage.error('获取学习计划数据失败，请查看后端日志')
  })
}
function handleCurrentChange(page) {
  currentPage.value = page
  getdata()
}

// 新增：分页条数切换事件
function handleSizeChange(size) {
  pageSize.value = size
  currentPage.value = 1
  getdata()
}

function handleDelete(id) {
  axios({
    method: 'get',
    url: 'http://127.0.0.1:8080/deleteuserplan',
    params: { id: id }
  }).then(res => {
    getdata()
  }).catch(err => {
    console.error('删除失败:', err)
    ElMessage.error('删除学习计划失败，请查看后端日志')
  })
}

const dialogVisible = ref(false)
const addform = reactive({
  id: '',
  user_id: '',
  career_id: '',
  plan_name: '',
  progress: '',
  status: '',
  start_time: null,
  end_time: null
});
const isadd = ref(false)

function handleEdit(row) {
  isadd.value = false;
  dialogVisible.value = true;
  addform.id = row.id;
  addform.user_id = row.user_id;
  addform.career_id = row.career_id;
  addform.plan_name = row.plan_name;
  addform.progress = row.progress;
  addform.status = row.status;
  addform.start_time = row.start_time ? new Date(row.start_time) : null;
  addform.end_time = row.end_time ? new Date(row.end_time) : null;
}

function addplan() {
  isadd.value = true
  dialogVisible.value = true
  addform.id = null
  addform.user_id = ''
  addform.career_id = ''
  addform.plan_name = ''
  addform.progress = ''
  addform.status = ''
  addform.start_time = null
  addform.end_time = null
}

function formatDate(date) {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  const hours = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  const seconds = String(date.getSeconds()).padStart(2, '0');
  return `${year}-${month}-${day} ${hours}:${minutes}:${seconds}`;
}

function updatelearnplan() {
  if (!addform.user_id || !addform.career_id || !addform.plan_name) {
    ElMessage.error('用户ID、职业ID、计划名称为必填项');
    return;
  }
  if (!addform.start_time || !addform.end_time) {
    ElMessage.error('开始时间和结束时间必须选择');
    return;
  }
  const userIdNum = Number(addform.user_id);
  const careerIdNum = Number(addform.career_id);
  const progressNum = Number(addform.progress) || 0;
  const statusNum = Number(addform.status) || 0;

  if (isNaN(userIdNum) || isNaN(careerIdNum)) {
    ElMessage.error('用户ID、职业ID必须为数字');
    return;
  }
  if (progressNum < 0 || progressNum > 100) {
    ElMessage.error('进度必须在0-100之间');
    return;
  }

  const startTime = formatDate(addform.start_time);
  const endTime = formatDate(addform.end_time);

  const params = {
    user_id: userIdNum,
    career_id: careerIdNum,
    plan_name: addform.plan_name.trim(),
    progress: progressNum,
    status: statusNum,
    start_time: startTime,
    end_time: endTime
  };

  if (isadd.value) {
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/adduserplan',
      params: params
    }).then(res => {
      if (res.data.code === 0 || res.data.msg === '添加成功') {
        ElMessage.success('新增成功');
        getdata();
        dialogVisible.value = false;
      } else {
        ElMessage.error('新增失败：' + res.data.msg);
      }
    }).catch(err => {
      console.error('新增失败:', err);
      ElMessage.error('新增失败，请查看后端日志');
    });
  } else {
    params.id = Number(addform.id);
    axios({
      method: 'get',
      url: 'http://127.0.0.1:8080/updateuserplan',
      params: params
    }).then(res => {
      if (res.data.code === 0 || res.data.msg === '修改成功') {
        ElMessage.success('修改成功');
        getdata();
        dialogVisible.value = false;
      } else {
        ElMessage.error('修改失败：' + res.data.msg);
      }
    }).catch(err => {
      console.error('修改失败:', err);
      ElMessage.error('修改失败，请查看后端日志');
    });
  }
}

function handleClose() {
  dialogVisible.value = false
}
</script>

<style>
</style>