# ymtr-render-patch
将 YMTR 铁路仪表板与颜色选择器的超大立即模式批次拆分为多次提交，规避 Radeon OpenGL 驱动在超大批次上的渲染失效。Split the large immediate mode batch of the YMTR railway dashboard and color selector into multiple submissions to avoid rendering failures in Radeon OpenGL drivers with oversized batches.
