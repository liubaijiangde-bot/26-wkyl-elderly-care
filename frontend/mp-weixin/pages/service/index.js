"use strict";
const common_vendor = require("../../common/vendor.js");
const pages_api_service = require("../api/service.js");
require("../../utils/request.js");
require("../../utils/env.js");
if (!Array) {
  const _component_NavBar = common_vendor.resolveComponent("NavBar");
  const _component_net_fail = common_vendor.resolveComponent("net-fail");
  const _component_UniFooter = common_vendor.resolveComponent("UniFooter");
  (_component_NavBar + _component_net_fail + _component_UniFooter)();
}
if (!Math) {
  List();
}
const List = () => "./components/List.js";
const _sfc_main = {
  __name: "index",
  setup(__props) {
    const itemData = common_vendor.ref([]);
    const moreStatus = common_vendor.ref("more");
    const netStatus = common_vendor.ref(true);
    const loading = common_vendor.ref(false);
    let params = common_vendor.reactive({
      pageNum: 1,
      pageSize: 10
    });
    const pageNum = common_vendor.ref(1);
    // [修复] Step2+Step4: 用 hasMore(bool) 替代原来的 isSendRequest + pages，
    // 结束条件改为「返回数据条数 < pageSize」，不再依赖后端 pages 字段
    const hasMore = common_vendor.ref(true);
    // [修复] Step2: 加载锁，防止 onReachBottom 在防抖期间被重复触发
    const isLoadingMore = common_vendor.ref(false);
    // [修复] Step6: 保存触底定时器 ID，onShow 时可以清除孤儿定时器
    let reachBottomTimer = null;
    // [修复] Step3: 基于 id 的 Map 去重，防止后台数据变动或网络延迟导致重复条目
    const loadedIdMap = /* @__PURE__ */ new Map();
    const capsuleBottom = common_vendor.ref();
    common_vendor.onLoad((option) => {
      common_vendor.index.getSystemInfo({
        success: () => {
          capsuleBottom.value = common_vendor.index.getMenuButtonBoundingClientRect().bottom + 55;
        }
      });
      if (option.name !== void 0) {
        params.name = option.name;
      }
    });
    common_vendor.onShow(() => {
      // [修复] Step6: 进页面时先把上一次遗留的触底定时器杀掉，
      // 否则这个孤儿定时器会带着旧页码去请求，导致数据重复追加
      if (reachBottomTimer) {
        clearTimeout(reachBottomTimer);
        reachBottomTimer = null;
      }
      // [修复] Step2+Step4: 每次进入页面重置所有分页状态，
      // pageNum=1, hasMore=true, isLoadingMore=false, 清空列表和去重Map
      pageNum.value = 1;
      hasMore.value = true;
      isLoadingMore.value = false;
      itemData.value = [];
      loadedIdMap.clear();
      getNewData();
    });
    const getNewData = async () => {
      params = {
        ...params,
        pageNum: pageNum.value
      };
      // [修复] Step4: 如果没有更多数据了，直接返回，同时重置加载锁
      if (!hasMore.value) {
        isLoadingMore.value = false;
        return;
      }
      moreStatus.value = "loading";
      loading.value = false;
      await pages_api_service.getServiceList(params).then((res) => {
        if (res.code == 200) {
          const items = res.rows == null ? [] : res.rows;
          // [修复] Step3: 基于 id 的 Map 去重 ——
          // 遍历返回数据，只保留 loadedIdMap 中不存在的条目，
          // 防止因网络重试、后台数据变动等原因导致同一条数据被多次追加
          const newItems = [];
          items.forEach((item) => {
            if (item.id != null && !loadedIdMap.has(item.id)) {
              loadedIdMap.set(item.id, true);
              newItems.push(item);
            } else if (item.id == null) {
              // id 为空的兜底：仍然加入但不去重（无法判断唯一性）
              newItems.push(item);
            }
          });
          // [修复] Step4: 用「返回数据条数 < pageSize」判断是否到底，
          // 不再依赖后端返回的 pages 总数字段，避免后端计算偏差导致死循环
          hasMore.value = items.length >= params.pageSize;
          moreStatus.value = hasMore.value ? "more" : "noMore";
          // 第一页直接替换，后续页追加
          params.pageNum == 1 ? itemData.value = void 0 : null;
          itemData.value = itemData.value ? [...itemData.value, ...newItems] : newItems;
          common_vendor.index.stopPullDownRefresh();
          netStatus.value = true;
          loading.value = true;
        }
      }).catch((err) => {
        common_vendor.index.showToast({
          title: err.msg,
          duration: 1e3,
          icon: "none"
        });
        netStatus.value = false;
      }).finally(() => {
        // [修复] Step2: 请求结束（无论成功失败）都释放加载锁
        isLoadingMore.value = false;
      });
    };
    const handleToRefresh = () => {
      // [修复] Step6: 点击重试也要清除残留定时器
      if (reachBottomTimer) {
        clearTimeout(reachBottomTimer);
        reachBottomTimer = null;
      }
      // [修复] 原代码: params.value.pageNum = 1 → 崩溃！
      // params 是 reactive 对象，没有 .value 属性，这里直接赋值即可
      params.pageNum = 1;
      pageNum.value = 1;
      hasMore.value = true;
      isLoadingMore.value = false;
      loadedIdMap.clear();
      getNewData();
    };
    const onReachBottom = () => {
      // [修复] Step2: 加载锁检查 ——
      // 如果正在加载中（isLoadingMore=true），直接丢弃本次触底事件，
      // 这是防止「多个定时器叠加执行」的核心防线
      if (isLoadingMore.value) {
        return false;
      }
      // [修复] Step4: 用 hasMore 替代 pageNum >= pages 判断是否到底，
      // hasMore 是依据「返回数据条数 < pageSize」计算的，比后端 pages 更可靠
      if (!hasMore.value) {
        moreStatus.value = "noMore";
        return false;
      }
      // 上锁 → 1秒防抖 → 页码+1 → 请求
      isLoadingMore.value = true;
      moreStatus.value = "loading";
      reachBottomTimer = setTimeout(() => {
        reachBottomTimer = null;
        pageNum.value++;
        getNewData();
      }, 1e3);
    };
    const _setTabIndex = () => {};
    return (_ctx, _cache) => {
      return common_vendor.e({
        a: common_vendor.p({
          title: "服务下单",
          isShowBack: false,
          isShowSearch: true,
          params: common_vendor.unref(params)
        }),
        b: netStatus.value
      }, netStatus.value ? {
        c: common_vendor.o(_setTabIndex),
        d: common_vendor.o(onReachBottom),
        e: common_vendor.p({
          itemData: itemData.value,
          moreStatus: moreStatus.value,
          loading: loading.value
        }),
        f: capsuleBottom.value + "px"
      } : {
        g: common_vendor.p({
          handleToRefresh
        })
      }, {
        h: common_vendor.p({
          pagePath: "pages/family/index"
        })
      });
    };
  }
};
const MiniProgramPage = /* @__PURE__ */ common_vendor._export_sfc(_sfc_main, [["__scopeId", "data-v-f6ccea2d"], ["__file", "D:/project/2024/project-zhyl-xcx-uniapp-java-hongbo-v2.0/project-zhyl-xcx-uniapp-java2.0/pages/service/index.vue"]]);
wx.createPage(MiniProgramPage);
