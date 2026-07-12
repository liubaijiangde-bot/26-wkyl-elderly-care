"use strict";
const common_vendor = require("../common/vendor.js");
const addZero = (s) => {
  const num = Number(s);
  return num < 10 ? "0" + num : String(num);
};
const getTate = (val, time) => {
  const timeVal = val.split(".");
  const year = timeVal[0];
  const month = addZero(timeVal[1]);
  const day = addZero(timeVal[2]);
  let m = null;
  if (time === void 0) {
    m = year + "-" + month + "-" + day;
  } else {
    m = year + "-" + month + "-" + day + " " + time + ":00";
  }
  return m;
};

const getNow = (val) => {
    console.log('=== getNow 接收 ===');
    console.log('值：', val);
    console.log('类型：', typeof val);
    
    if (val) {
      // 非字符串类型统一用 Date 处理
      if (typeof val !== 'string') {
        let date = new Date(val);
        if (!isNaN(date.getTime())) {
          return addZero(date.getFullYear()) + "." + addZero(date.getMonth() + 1) + "." + addZero(date.getDate());
        }
        return "";
      }
      
      // 下面是原有的字符串处理逻辑（不变）
      let datePart = val.split(" ")[0] || val.split("T")[0] || val;
      let parts = datePart.split("-");
      if (parts.length !== 3) parts = datePart.split(".");
      if (parts.length === 3) {
        return addZero(parts[0]) + "." + addZero(parts[1]) + "." + addZero(parts[2]);
      }
    }
    
    // 兜底
    if (val != null) {
      let date = new Date(val);
      if (!isNaN(date.getTime())) {
        return addZero(date.getFullYear()) + "." + addZero(date.getMonth() + 1) + "." + addZero(date.getDate());
      }
    }
    return "";
  };
const getNowMonth = (val) => {
  return val.replace("-", ".");
};
const getTime = (val) => {
  if (val) {
    // 尝试从已知格式字符串中直接提取时间部分
    // 格式1: "2026-07-11 10:30:00" (空格分隔)
    let parts = val.split(" ");
    if (parts.length >= 2) {
      let timeParts = parts[1].split(":");
      if (timeParts.length >= 2) {
        return addZero(timeParts[0]) + ":" + addZero(timeParts[1]);
      }
    }
    // 格式2: "2026-07-11T10:30:00" (T分隔符，ISO 8601)
    parts = val.split("T");
    if (parts.length >= 2) {
      let timeParts = parts[1].split(":");
      if (timeParts.length >= 2) {
        return addZero(timeParts[0]) + ":" + addZero(timeParts[1]);
      }
    }
    // 兜底：使用 Date 解析
    let date = new Date(val);
    if (!isNaN(date.getTime())) {
      return addZero(date.getHours()) + ":" + addZero(date.getMinutes());
    }
  }
  return "";
};
const getAllTime = (val) => {
  if (val) {
    let parts = val.split(" ");
    if (parts.length >= 2) {
      // "2026-07-12 11:00:00" 格式
      let dateParts = parts[0].split("-");
      if (dateParts.length === 3) {
        let timeParts = parts[1].split(":");
        return addZero(dateParts[0]) + "." + addZero(dateParts[1]) + "." + addZero(dateParts[2])
          + " " + addZero(timeParts[0]) + ":" + addZero(timeParts[1]) + ":" + addZero(timeParts[2] || "00");
      }
    }
    parts = val.split("T");
    if (parts.length >= 2) {
      // "2026-07-12T11:00:00" ISO 格式
      let dateParts = parts[0].split("-");
      if (dateParts.length === 3) {
        let timeParts = parts[1].split(":");
        return addZero(dateParts[0]) + "." + addZero(dateParts[1]) + "." + addZero(dateParts[2])
          + " " + addZero(timeParts[0]) + ":" + addZero(timeParts[1]) + ":" + addZero(timeParts[2] || "00");
      }
    }
  }
  // 兜底：使用 Date 解析
  if (val != null) {
    let date = new Date(val);
    if (!isNaN(date.getTime())) {
      let y = date.getFullYear();
      let m = date.getMonth() + 1;
      let d = date.getDate();
      let h = date.getHours();
      let min = date.getMinutes();
      let sec = date.getSeconds();
      return addZero(y) + "." + addZero(m) + "." + addZero(d) + " " + addZero(h) + ":" + addZero(min) + ":" + addZero(sec);
    }
  }
  return "--";
};
const timeToSec = (time) => {
  if (time != null) {
    let s = "";
    let hour = time.split(":")[0];
    let min = time.split(":")[1];
    s = Number(hour) * 60 + Number(min);
    return s;
  }
};
const getTateTime = (time) => {
  const t = time.replace(/\./g, "/");
  return t;
};
const getTSec = (time) => {
  const timeVal = time.split(".");
  const year = timeVal[0];
  const month = timeVal[1];
  const day = timeVal[2];
  return year + "/" + month + "/" + day;
};
const getDsec = (time) => {
  const times = getTSec(time);
  const sec = new Date(times).getTime();
  return sec;
};
const tostTip = (val) => {
  common_vendor.index.showToast({
    title: val,
    icon: "none",
    background: "#ffaa00",
    duration: 1500,
    position: "bottom"
  });
};
function decimalsReplenish(value) {
  value = typeof value === "string" ? Number(value) : value;
  if (!value)
    return "0.00";
  value = value.toFixed(2);
  const intPart = Math.trunc(value);
  let intPartFormat = intPart.toString().replace(/(\d)(?=(?:\d{3})+$)/g, "$1,");
  if (intPartFormat.indexOf(",") !== -1) {
    intPartFormat = intPartFormat.split(",").join("");
  }
  let floatPart = ".00";
  const value2Array = value.split(".");
  if (value2Array.length === 2) {
    floatPart = value2Array[1].toString();
    if (floatPart.length === 1) {
      return `${intPartFormat}.${floatPart}0`;
    }
    return `${intPartFormat}.${floatPart}`;
  }
  return intPartFormat + floatPart;
}
const warnBlank = (val) => {
  let data = "";
  if (val.detail !== void 0 && val.detail.value !== void 0) {
    data = val.detail.value;
  } else {
    data = val;
  }
  return data.replace(/\s/g, "");
};
exports.addZero = addZero;
exports.decimalsReplenish = decimalsReplenish;
exports.getAllTime = getAllTime;
exports.getDsec = getDsec;
exports.getNow = getNow;
exports.getNowMonth = getNowMonth;
exports.getTate = getTate;
exports.getTateTime = getTateTime;
exports.getTime = getTime;
exports.timeToSec = timeToSec;
exports.tostTip = tostTip;
exports.warnBlank = warnBlank;
