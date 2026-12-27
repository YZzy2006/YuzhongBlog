import request from '../utils/request'
export const getTrafficSummary = params => request.get('/admin/traffic/summary', { params })
export const getTrafficLogs = params => request.get('/admin/traffic/logs', { params })
