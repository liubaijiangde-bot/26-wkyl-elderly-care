import request from '@/utils/request'

// 查询入住配置列表
export function listConfig(query) {
  return request({
    url: '/nursing/config/list',
    method: 'get',
    params: query
  })
}

// 查询入住配置详细
export function getConfig(id) {
  return request({
    url: '/nursing/config/' + id,
    method: 'get'
  })
}

// 新增入住配置
export function addConfig(data) {
  return request({
    url: '/nursing/config',
    method: 'post',
    data: data
  })
}

// 修改入住配置
export function updateConfig(data) {
  return request({
    url: '/nursing/config',
    method: 'put',
    data: data
  })
}

// 删除入住配置
export function delConfig(id) {
  return request({
    url: '/nursing/config/' + id,
    method: 'delete'
  })
}
