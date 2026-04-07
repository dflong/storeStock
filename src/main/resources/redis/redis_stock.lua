-- 传入参数：
-- KEYS[1]: 存储库存字符串的Redis Key
-- ARGV[1]: 开始日期(数字)
-- ARGV[2]: 结束日期(数字)
-- ARGV[3]: 所需最小库存(数字)

local stockStr = redis.call('GET', KEYS[1])
if not stockStr or stockStr == '' then
    return -1  -- 无库存数据，不满足
end

local startDate = tonumber(ARGV[1])
local endDate = tonumber(ARGV[2])
local required = tonumber(ARGV[3])

-- 1. 解析并拆分字符串
local points = {}
local arr1 = {}

for part in string.gmatch(stockStr, '([^,]+)') do
    table.insert(arr1, part)
end

for _, v in ipairs(arr1) do
    local d, s = string.match(v, '^(%d+)_(%d+)$')
    if d and s then
        table.insert(points, {date = tonumber(d), stock = tonumber(s)})
    end
end

-- 2. 按日期升序排序
table.sort(points, function(a, b)
    return a.date < b.date
end)

local len = #points
if len == 0 then
    return 0
end

-- 3. 遍历每个区间，校验所有重叠段库存
for i = 1, len do
    local curr = points[i]
    local segStart = curr.date
    local segStock = curr.stock
    
    -- 区间结束日期
    local segEnd
    if i == len then
        segEnd = 99999999  -- 最大日期标识
    else
        segEnd = points[i+1].date - 1
    end
    
    -- 计算交集
    local overlapStart = math.max(segStart, startDate)
    local overlapEnd = math.min(segEnd, endDate)
    
    -- 存在交集且库存不足，直接返回不满足
    if overlapStart <= overlapEnd and segStock < required then
        return 0
    end
end

-- 所有区间均满足
return 1