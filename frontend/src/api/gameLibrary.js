import request from '../utils/request'
export const getGameLibrary = params => request.get('/api/game-library', { params })
export const getGameLibrarySummary = () => request.get('/api/game-library/summary')
export const getAdminGames = params => request.get('/admin/game-library', { params })
export const createGame = data => request.post('/admin/game-library', data)
export const updateGame = (id, data) => request.put(`/admin/game-library/${id}`, data)
export const deleteGame = id => request.delete(`/admin/game-library/${id}`)
export const getSteamSettings = () => request.get('/admin/game-library/steam/settings')
export const saveSteamSettings = data => request.put('/admin/game-library/steam/settings', data)
export const testSteamConnection = () => request.post('/admin/game-library/steam/test', {}, { timeout: 45000 })
export const syncSteamLibrary = () => request.post('/admin/game-library/steam/sync')
export const getSteamSyncStatus = () => request.get('/admin/game-library/steam/status')

export const getSteamCoverCacheStatus = () => request.get('/admin/game-library/steam/covers/status')
export const retrySteamCoverCache = () => request.post('/admin/game-library/steam/covers/retry')

export const parseGameSearch = message => request.post('/api/ai/search/games/parse', { message }, { timeout: 45000 })
