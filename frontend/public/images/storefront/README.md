# Ảnh giao diện WaterBus

`waterbus-hero.png` là ảnh cảm hứng cho banner, được tạo bằng công cụ tích hợp `imagegen`. Không phải ảnh của các sản phẩm cụ thể đang được bán. Ảnh sản phẩm tiếp tục lấy từ API.

Prompt tạo ảnh:

> Photorealistic premium beverage advertising background, wide landscape 3:2. On right two thirds, chilled orange juice glass, unlabeled sage green can with condensation, clear water bottle and iced coffee on cream travertine, oranges and leaves, afternoon sun. Left third empty dark forest green shadows for white HTML headline. Warm amber and forest green, premium natural editorial photography. No text, logos, watermark or UI.

Chữ và nút trên banner được dựng bằng HTML trong `src/components/customer/home/HomeHero.jsx`, có thể sửa và co giãn theo màn hình.

`product-studio.png` là nền studio màu kem và bục đá trưng bày, tạo bằng công cụ tích hợp `imagegen`. CSS ghép nền phía sau ảnh sản phẩm thật; ảnh sản phẩm từ API được giữ nguyên.

Prompt tạo nền sản phẩm:

> Use case: product-mockup. Asset type: reusable empty background image behind real cutout beverage products in a Vietnamese online store, square 1024 x 1024 composition. Create a beautiful photorealistic premium minimalist tabletop studio backdrop, warm ivory and very pale champagne beige. Completely EMPTY central space for a tall milk carton or drink bottle to be composited later with HTML. At the very bottom, a single low broad matte ivory travertine display plinth, with its flat elliptical top surface around 85 percent down from the top of the image. Plinth centered, spans about 80 percent of image width, rises just a little from the bottom edge. Seamless warm off-white wall behind, subtle diagonal afternoon window-light shadows softly falling only along the upper right edge and side wall, gentle tactile plaster texture, soft natural luminous lighting, realistic quiet shadows, understated premium beverage product photography aesthetic. Leave central 65 percent of image width and upper 82 percent of image height clear, very light and unoccupied so any colorful bottle remains the focus. No products, no containers, no bottles, no glasses, no plants, no props, no fruit, no text, no logos, no border, no watermark. Avoid circles on the wall, ornate scenery or strong contrast.
