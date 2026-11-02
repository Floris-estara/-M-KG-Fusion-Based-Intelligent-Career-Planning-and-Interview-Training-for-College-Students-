import {
	createRouter,
	createWebHashHistory
} from 'vue-router';
import Management from '../components/UserManagement.vue';
import Dashboard from '../components/Dashboard.vue';
import CareerManagement from '../components/CareerManagement.vue';
import InterviewManagement from '../components/InterviewManagement.vue';
import UserLearnPlan from '../components/UserLearnPlan.vue';
import UserDetail from '../components/UserDetail.vue';
import UserAssessment from '../components/UserAssessment.vue';
import UserPotrait from '../components/UserPotrait.vue';
import UserAccountManagement from '../components/UserAccountManagement.vue';
import Career from '../components/Career.vue';
import Skill from '../components/Skill.vue';
import SkillLearnResouce from '../components/SkillLearnResouce.vue';
import ResourceManagement from '../components/ResourceManagement.vue';
import CarreerSkill from '../components/CarreerSkill.vue';
import Learn from '../components/Learn.vue';
import Login from '../components/Login.vue';
import Register from '../components/Register.vue';
import Start from '../components/Start.vue';
import Body from '../components/Body.vue';
import UserHome from '../components/UserHome.vue';
import UserAi from '../components/UserAi.vue';
import EnhancedAssessment from '../components/EnhancedAssessment.vue';
import SimpleAssessmentReport from '../components/SimpleAssessmentReport.vue';
import UserLearnProceed from '../components/UserLearnProceed.vue';
import PesonCentre from '../components/PesonCentre.vue';
import UserProfile from '../components/UserProfile.vue';
import ReviewComment from '../components/ReviewComment.vue';
import Resource from '../components/Resource.vue';
import UserCareerMatch from '../components/UserCareerMatch.vue';
import Task from '../components/Task.vue';
import ClientCareer from '../components/ClientCareer.vue';
import UserMockInterview from '../components/UserMockInterview.vue';
import UserMockInterviewV2 from '../components/UserMockInterviewV2.vue';
import UserInterviewProcess from '../components/UserInterviewProcess.vue';
import UserAIInterviewProcess from '../components/UserAIInterviewProcess.vue';
import UserAIInterviewReport from '../components/UserAIInterviewReport.vue';
import UserInterviewHistory from '../components/UserInterviewHistory.vue';
import CareerMatch from '../components/CareerMatch.vue';
import UserCareer from '../components/UserCareer.vue';
import UserDataDashboard from '../components/UserDataDashboard.vue';
import UserQuickAssessment from '../components/UserQuickAssessment.vue';
import LearningPath from '../components/LearningPath.vue';
import UserBasicPortraitIntake from '../components/UserBasicPortraitIntake.vue';
import CareerPortrait from '../components/CareerPortrait.vue';
import CareerFullPath from '../components/CareerFullPath.vue';
import AdminOperationsConsole from '../components/AdminOperationsConsole.vue';
import HybridSearch from '../components/HybridSearch.vue';

const routes = [{
		path: '/',
		redirect: '/start'
	}, {
		path: '/hybrid-search',
		name: 'HybridSearch',
		component: HybridSearch,
		meta: {
			title: '智能职业搜索'
		}
	}, {
		path: '/login',
		name: 'Login',
		component: Login,
		meta: {
			title: '登录'
		}
	},{
		path: '/usercareer',
		name: 'UserCareer',
		component: UserCareer,
		meta: {
			title: '用户职业匹配'
		}
	},{
		path: '/clientcareer',
		name: 'ClientCareer',
		component: ClientCareer,
		meta: {
			title: '用户职业差距'
		}
	},{
		path: '/careermatch',
		name: 'CareerMatch',
		component: CareerMatch,
		meta: {
			title: '用户职业匹配'
		}
	},{
		path: '/usercareermatch',
		name: 'UserCareerMatch',
		component: UserCareerMatch,
		meta: {
			title: '登录'
		}
	},{
		path: '/userMockInterview',
		name: 'UserMockInterview',
		component: UserMockInterview,
		meta: {
			title: '模拟面试'
		}
	},{
		path: '/userMockInterviewV2',
		name: 'UserMockInterviewV2',
		component: UserMockInterviewV2,
		meta: {
			title: 'AI模拟面试'
		}
	},{
		path: '/userInterviewProcess',
		name: 'UserInterviewProcess',
		component: UserInterviewProcess,
		meta: {
			title: '面试进行中'
		}
	},{
		path: '/userAIInterviewProcess',
		name: 'UserAIInterviewProcess',
		component: UserAIInterviewProcess,
		meta: {
			title: 'AI面试进行中'
		}
	},{
		path: '/userAIInterviewReport',
		name: 'UserAIInterviewReport',
		component: UserAIInterviewReport,
		meta: {
			title: 'AI面试报告'
		}
	},{
		path: '/userInterviewHistory',
		name: 'UserInterviewHistory',
		component: UserInterviewHistory,
		meta: {
			title: 'AI面试记录'
		}
	}, {
		path: '/task',
		name: 'Task',
		component: Task,
		meta: {
			title: '登录'
		}
	},{
		path: '/resource',
		name: 'Resource',
		component: Resource,
		meta: {
			title: '登录'
		}
	},{
		path: '/reviewcomment',
		name: 'ReviewComment',
		component: ReviewComment,
		meta: {
			title: '登录'
		}
	},
	{
		path: '/userprofile',
		name: 'UserProfile',
		component: UserProfile,
		meta: {
			title: '登录'
		}
	},{
		path: '/pesonCentre',
		name: 'PesonCentre',
		component: PesonCentre,
		meta: {
			title: '登录'
		}
	}, 	{
		path: '/userhome',
		name: 'UserHome',
		component: UserHome,
		meta: {
			title: '用户首页'
		}
	},
	{
		path: '/userDataDashboard',
		name: 'UserDataDashboard',
		component: UserDataDashboard,
		meta: {
			title: '个人数据看板'
		}
	},
	{
		path: '/register',
		name: 'Register',
		component: Register,
		meta: {
			title: '注册'
		}
	},
	{
		path: '/userAi',
		name: 'UserAi',
		component: UserAi, // 恢复原版本
		meta: {
			title: 'AI测评'
		}
	},
	{
		path: '/quick-assessment',
		name: 'QuickAssessment',
		component: UserQuickAssessment,
		meta: {
			title: '快速测评'
		}
	},
	{
		path: '/learning-path',
		name: 'LearningPath',
		component: LearningPath,
		meta: {
			title: '学习路径'
		}
	},
	{
		path: '/assessment/report',
		name: 'AssessmentReport',
		component: SimpleAssessmentReport,
		meta: {
			title: '测评报告'
		}
	},
	{
		path: '/portrait-intake',
		name: 'PortraitIntake',
		component: UserBasicPortraitIntake,
		meta: {
			title: '简历建像'
		}
	},
	{
		path: '/career-portrait',
		name: 'CareerPortrait',
		component: CareerPortrait,
		meta: {
			title: '职业画像'
		}
	},
	{
		path: '/career-full-path',
		name: 'CareerFullPath',
		component: CareerFullPath,
		meta: {
			title: '职业目标与路径规划'
		}
	},{
		path: '/userLearnProceed',
		name: 'UserLearnProceed',
		component: UserLearnProceed,
		meta: {
			title: '继续学习'
		}
	}, {
		path: '/start',
		name: 'Start',
		component: Start,
		meta: {
			title: '注册'
		}
	}, {
		path: '/body',
		name: 'Body',
		component: Body,
		// 修复1：把Body路由的meta属性移到children前面（原缩进错误导致语法不合法）
		redirect: 'users/portrait',
		meta: {
			title: '开始'
		},
		children: [{
			path: '/dashboard',
			name: 'Dashboard',
			component: Dashboard,
			meta: {
				title: '系统仪表盘'
			}
		},{
			path: '/operations',
			name: 'AdminOperations',
			component: AdminOperationsConsole,
			meta: {
				title: '运营看板'
			}
		},{
			path: '/users',
			name: 'UserManagement',
			component: Management,
			redirect: '/users/accounts',
			children: [{
					path: 'accounts',
					component: UserAccountManagement,
					meta: {
						title: '前端用户账号'
					}
				},
				{
					path: 'portrait',
					component: UserPotrait,
					meta: {
						title: '用户画像'
					}
				},
				{
					path: 'user-detail',
					component: UserDetail,
					meta: {
						title: '用户详情'
					}
				},
				{
					path: 'learn-plan',
					component: UserLearnPlan,
					meta: {
						title: '学习计划'
					}
				}
			],
			meta: {
				title: '用户管理'
			}
		}, {
			path: '/careers',
			name: 'CareerManagement',
			component: CareerManagement,
			redirect: '/careers/user-assessment',
			children: [{
					path: 'user-assessment',
					component: UserAssessment,
					meta: {
						title: '用户评估'
					}
				},
				{
					path: 'user-career',
					component: UserCareer,
					meta: {
						title: '职业规划'
					}
				}
			],
			meta: {
				title: '职业匹配管理'
			}
		}, {
			path: '/resource',
			name: 'ResourceManagement',
			component: ResourceManagement,
			redirect: '/resource/career',
			children: [{
					path: 'career',
					component: Career,
					meta: {
						title: '职业管理'
					}
				},
				{
					path: 'skill',
					component: Skill,
					meta: {
						title: '技能管理'
					}
				},
				{
					path: 'career-skill',
					component: CarreerSkill,
					meta: {
						title: '职业-技能关联'
					}
				},
				{
					path: 'learn',
					component: Learn,
					meta: {
						title: '资源管理'
					}
				},
				{
					path: 'skill-learn',
					component: SkillLearnResouce,
					meta: {
						title: '资源技能'
					}
				}
			],
			meta: {
				title: '资源管理'
			}
		}, {
			path: '/interviews',
			name: 'InterviewManagement',
			component: InterviewManagement,
			meta: {
				title: '模拟面试管理'
			}
		}]
	}
];

const router = createRouter({
	history: createWebHashHistory(),
	routes
});

// 修复2：优化标题获取逻辑（避免子路由无标题时报错，不修改原有命名/逻辑）
router.beforeEach((to, from, next) => {
	// 兼容子路由/父路由标题获取，避免 to.parent 不存在时报错
	document.title = to.meta.title || (to.parent && to.parent.meta.title) || '默认标题';
	next();
});

export default router;