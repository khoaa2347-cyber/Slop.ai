package com.example.data.local

import com.example.core.TextNormalizer

/**
 * 30 chuyên đề Ngữ văn trọng tâm đầy đủ THCS, THPT và Kỹ năng làm văn / Biện pháp tu từ.
 * Lưu ý: trường `formula` chứa Khung dàn ý / Công thức nhận diện; trường `example` chứa Dẫn chứng tiêu biểu.
 */
object KnowledgeSeedLiterature {

    private fun van(
        id: String,
        level: String,
        title: String,
        summary: String,
        outline: String,
        explanation: String,
        quotes: String,
        extraKeywords: String,
    ): KnowledgeEntity = KnowledgeEntity(
        id = id,
        subject = "VAN",
        level = level,
        title = title,
        summary = summary,
        formula = outline,
        explanation = explanation,
        example = quotes,
        keywordsNormalized = TextNormalizer.normalize("$title $summary $extraKeywords"),
    )

    fun buildEntries(): List<KnowledgeEntity> = listOf(
        // ==================== KỸ NĂNG & LÝ THUYẾT VĂN HỌC (6) ====================
        van(
            id = "van_01",
            level = "Kỹ năng",
            title = "12 Biện pháp tu từ thường gặp",
            summary = "Cách nhận diện nhanh và nêu đúng tác dụng (gợi hình, gợi cảm, nhấn mạnh) khi đọc hiểu.",
            outline = "1. So sánh (như, tựa, là, bằng) | 2. Nhân hóa (vật mang tính người)\n3. Ẩn dụ (so sánh ngầm) | 4. Hoán dụ (lấy bộ phận chỉ toàn thể / vật chứa)\n5. Điệp ngữ (lặp từ/cấu trúc) | 6. Liệt kê (kể nối tiếp)\n7. Nói quá (phóng đại) | 8. Nói giảm nói tránh\n9. Đối lập / Tương phản | 10. Đảo ngữ (đưa vị ngữ lên đầu)\n11. Câu hỏi tu từ | 12. Chơi chữ",
            explanation = "• Công thức trả lời câu hỏi tác dụng (ăn trọn điểm):\n  1) Gọi tên chính xác biện pháp + chỉ ra từ ngữ/hình ảnh thể hiện.\n  2) Tác dụng nghệ thuật: làm câu thơ/văn sinh động, giàu hình ảnh, tăng nhạc điệu, tạo ấn tượng.\n  3) Tác dụng nội dung: nhấn mạnh đặc điểm/tư tưởng gì? Bộc lộ thái độ, cảm xúc gì của tác giả?\n• Mẹo phân biệt Ẩn dụ vs Hoán dụ: Ẩn dụ dựa trên nét GIỐNG NHAU (vd: \"Mặt trời của mẹ\" = em bé); Hoán dụ dựa trên quan hệ GẦN GŨI (vd: \"Áo chàm\" = người dân Việt Bắc).",
            quotes = "So sánh: \"Trẻ em như búp trên cành\" (Hồ Chí Minh).\nHoán dụ: \"Áo chàm đưa buổi phân ly\" (Tố Hữu).\nẨn dụ: \"Ngày ngày mặt trời đi qua trên lăng / Thấy một mặt trời trong lăng rất đỏ\" (Viễn Phương).",
            extraKeywords = "bien phap tu tu so sanh an du hoan du nhan hoa diep ngu liet ke noi qua dao ngu cau hoi tu tu tac dung doc hieu ngu van"
        ),
        van(
            id = "van_02",
            level = "Kỹ năng",
            title = "6 Phương thức biểu đạt (PTBĐ)",
            summary = "Nhận diện chính xác PTBĐ chính trong câu 1 đề đọc hiểu THCS & THPT.",
            outline = "1. Tự sự (kể chuyện, nhân vật, cốt truyện)\n2. Miêu tả (tái hiện đặc điểm, màu sắc, âm thanh)\n3. Biểu cảm (bộc lộ tình cảm, cảm xúc — thường là thơ)\n4. Nghị luận (bàn luận, luận điểm, lí lẽ, dẫn chứng)\n5. Thuyết minh (cung cấp tri thức khách quan, số liệu)\n6. Hành chính - công vụ (đơn từ, luật, thông báo)",
            explanation = "• Đề hỏi \"PTBĐ chính\" → CHỈ ghi ĐÚNG 1 phương thức.\n• Thơ trữ tình → hầu hết là Biểu cảm.\n• Truyện ngắn, tiểu thuyết, cổ tích → Tự sự.\n• Bài báo bàn về đạo đức, lối sống, hiện tượng xã hội → Nghị luận.\n• Đoạn giới thiệu di tích, loài vật, quy trình, phát minh → Thuyết minh.",
            quotes = "Đoạn thơ \"Sóng\" → Biểu cảm.\nĐoạn trích \"Tuyên ngôn Độc lập\" → Nghị luận.\nĐoạn trích \"Vợ nhặt\" → Tự sự.",
            extraKeywords = "phuong thuc bieu dat ptbd tu su mieu ta bieu cam nghi luan thuyet minh hanh chinh cong vu doc hieu"
        ),
        van(
            id = "van_03",
            level = "Kỹ năng",
            title = "6 Phong cách ngôn ngữ & 6 Thao tác lập luận",
            summary = "Phân biệt phong cách ngôn ngữ văn bản và các thao tác lập luận trong nghị luận.",
            outline = "PCNN: Sinh hoạt | Nghệ thuật | Báo chí | Chính luận | Khoa học | Hành chính\nTTLL: Giải thích | Phân tích | Chứng minh | So sánh | Bình luận | Bác bỏ",
            explanation = "• Phong cách ngôn ngữ (PCNN):\n  - Nghệ thuật: thơ, truyện, kịch, bút ký giàu hình ảnh.\n  - Báo chí: tin tức, phóng sự, phỏng vấn có thời gian/nguồn báo.\n  - Chính luận: bàn vấn đề chính trị, xã hội, đạo đức (có lập trường rõ).\n  - Khoa học: SGK, nghiên cứu, thuật ngữ chuyên môn.\n• Thao tác lập luận (TTLL):\n  - Giải thích: trả lời \"Là gì?\".\n  - Phân tích: chia nhỏ vấn đề để mổ xẻ.\n  - Chứng minh: đưa dẫn chứng thực tế thuyết phục.\n  - Bình luận: đánh giá đúng/sai, hay/dở.\n  - Bác bỏ: phủ nhận quan điểm sai lầm.",
            quotes = "Tin trên báo Tuổi Trẻ → PCNN Báo chí.\nTruyện Kiều → PCNN Nghệ thuật.\nDùng \"A là...\" → Thao tác Giải thích; nêu tấm gương → Chứng minh.",
            extraKeywords = "phong cach ngon ngu pcnn thao tac lap luan ttll chinh luan nghe thuat bao chi khoa hoc giai thich chung minh binh luan bac bo"
        ),
        van(
            id = "van_04",
            level = "Kỹ năng",
            title = "Các thể thơ Việt Nam & Cách nhận biết",
            summary = "Mẹo đếm số tiếng mỗi dòng để gọi đúng tên thể thơ trong 5 giây.",
            outline = "Lục bát: 6 - 8 - 6 - 8 luân phiên\nSong thất lục bát: 7 - 7 - 6 - 8\nNgũ ngôn (5 chữ): mỗi dòng 5 tiếng\nThất ngôn tứ tuyệt: 4 dòng × 7 tiếng | Bát cú: 8 dòng × 7 tiếng\nThơ 4/6/7/8 chữ hiện đại | Thơ tự do: số tiếng không đều",
            explanation = "• Bước 1: Đếm số tiếng (từ đơn) của 4 dòng liên tiếp.\n• Bước 2: Nếu 6-8 đều nhau → Lục bát (Việt Bắc, Truyện Kiều). Nếu 7-7-6-8 → Song thất lục bát.\n• Bước 3: Nếu mỗi dòng 5 tiếng (Sóng, Sang thu, Ánh trăng) → 5 chữ. Mỗi dòng 7 tiếng (Đây thôn Vĩ Dạ, Tràng giang, Tây Tiến) → 7 chữ.\n• Bước 4: Nếu số tiếng dài ngắn thay đổi linh hoạt (Đất Nước, Đồng chí, Tiểu đội xe không kính) → Thơ tự do.",
            quotes = "6-8: \"Trăm năm trong cõi người ta / Chữ tài chữ mệnh khéo là ghét nhau\" → Lục bát.\n5 chữ: \"Dữ dội và dịu êm / Ồn ào và lặng lẽ\" → Thơ 5 chữ.",
            extraKeywords = "the tho luc bat song that luc bat ngu ngon that ngon tu tuyet bat cu tho tu do dem tieng doc hieu"
        ),
        van(
            id = "van_05",
            level = "Kỹ năng",
            title = "Dàn ý Nghị luận xã hội (200 chữ & 600 chữ)",
            summary = "Khung viết đoạn văn 200 chữ và bài văn 600 chữ sắc sảo, đủ ý, không lan man.",
            outline = "Mở: Dẫn dắt + Nêu đúng vấn đề cần bàn\nThân: 1. Giải thích → 2. Biểu hiện / Phân tích (Vì sao quan trọng?)\n      3. Dẫn chứng thực tế → 4. Phản đề (lật ngược vấn đề)\n      5. Bài học nhận thức & hành động\nKết: Khẳng định lại giá trị + thông điệp ngắn gọn",
            explanation = "• Đoạn văn 200 chữ: VIẾT 1 ĐOẠN DUY NHẤT (không xuống dòng), dài khoảng 2/3 trang giấy (~20–25 dòng), tập trung sâu vào ĐÚNG khía cạnh đề hỏi (ý nghĩa / nguyên nhân / giải pháp).\n• Dẫn chứng tốt phải CỤ THỂ, nổi tiếng, xác thực (vd: Nick Vujicic, thầy Nguyễn Ngọc Ký, Thomas Edison, H'Hen Niê, bác sĩ Đặng Thùy Trâm, đội tuyển Việt Nam...).\n• Tránh sáo rỗng: bài học hành động gắn với bản thân học sinh (tự học, kỷ luật, lắng nghe, chia sẻ).",
            quotes = "Mở đoạn trực tiếp: \"Trong hành trình trưởng thành của mỗi người, [vấn đề] chính là chiếc la bàn dẫn lối tới thành công.\"",
            extraKeywords = "nghi luan xa hoi nlxh doan van 200 chu bai van 600 chu dan y dan chung phan de lam van"
        ),
        van(
            id = "van_06",
            level = "Kỹ năng",
            title = "Dàn ý Nghị luận văn học (Phân tích thơ & truyện)",
            summary = "Công thức triển khai bài phân tích bài thơ, đoạn thơ, nhân vật truyện ngắn chuẩn điểm cao.",
            outline = "Mở bài: Tác giả + Tác phẩm + Vấn đề/Đoạn trích\nThân bài:\n  1. Khái quát: Hoàn cảnh sáng tác, vị trí đoạn trích, chủ đề\n  2. Phân tích chi tiết (bổ dọc theo khổ thơ / bổ ngang theo luận điểm nhân vật)\n     → Luôn đi từ TỪ NGỮ/NGHỆ THUẬT suy ra NỘI DUNG/CẢM XÚC\n  3. Đánh giá nghệ thuật & liên hệ mở rộng (so sánh tác phẩm cùng đề tài)\nKết bài: Khẳng định sức sống tác phẩm & cảm xúc lắng đọng",
            explanation = "• Khi phân tích THƠ: chẻ nhỏ từng hình ảnh, động từ, tính từ, vần nhịp, biện pháp tu từ rồi mới bình ý nghĩa — tuyệt đối không \"diễn xuôi\" bài thơ.\n• Khi phân tích NHÂN VẬT: làm rõ lai lịch/hoàn cảnh → ngoại hình → hành động & diễn biến tâm lý qua các chi tiết đắt giá → ý nghĩa tư tưởng (tố cáo hiện thực & giá trị nhân đạo).\n• Luôn trích dẫn ngắn gọn, chính xác câu thơ/chi tiết trong dấu ngoặc kép.",
            quotes = "Câu chuyển ý hay: \"Nếu ở khổ thơ trên tác giả khắc họa..., thì sang những dòng thơ tiếp theo mạch cảm xúc lại lắng sâu vào...\"",
            extraKeywords = "nghi luan van hoc nlvh phan tich tho phan tich nhan vat dan y mo bai ket bai cam nhan doan trich"
        ),

        // ==================== TÁC PHẨM THCS TRỌNG TÂM (11) ====================
        van(
            id = "van_07",
            level = "THCS",
            title = "Truyện Kiều – Nguyễn Du",
            summary = "Kiệt tác lục bát 3254 câu ca ngợi vẻ đẹp con người và tố cáo xã hội phong kiến tàn bạo.",
            outline = "3 phần: Gặp gỡ & đính ước | Gia biến & lưu lạc (15 năm) | Đoàn tụ\nĐoạn trích chính: Chị em Thúy Kiều · Cảnh ngày xuân · Kiều ở lầu Ngưng Bích\nNghệ thuật: Ước lệ tượng trưng, tả cảnh ngụ tình, điệp ngữ, lục bát điêu luyện",
            explanation = "• **Chị em Thúy Kiều**: Bút pháp ước lệ & đòn bẩy — Vân đẹp đoan trang, phúc hậu (*khuôn trăng đầy đặn*); Kiều đẹp sắc sảo mặn mà, tài sắc vẹn toàn (*làn thu thủy, nét xuân sơn*, *hoa ghen, liễu hờn* dự báo số phận).\n• **Kiều ở lầu Ngưng Bích**: Nỗi cô đơn tuyệt đối (*khóa xuân*, *mây sớm đèn khuya*), nỗi nhớ Kim Trọng trước (vì mang nỗi đau phụ tình), nhớ cha mẹ sau (lòng hiếu thảo), và 8 câu cuối tả cảnh ngụ tình với điệp ngữ *\"Buồn trông\"* diễn tả tâm trạng lo âu, bế tắc dâng trào.",
            quotes = "\"Buồn trông cửa bể chiều hôm / Thuyền ai thấp thoáng cánh buồm xa xa\"\n\"Mai cốt cách, tuyết tinh thần / Mỗi người một vẻ, mười phân vẹn mười.\"",
            extraKeywords = "truyen kieu nguyen du chi em thuy kieu thuy van kieu o lau ngung bich canh ngay xuan buon trong ta canh ngu tinh lop 9"
        ),
        van(
            id = "van_08",
            level = "THCS",
            title = "Đồng chí – Chính Hữu (1948)",
            summary = "Tình đồng chí thiêng liêng, bình dị của người lính nông dân đầu thời kỳ kháng chiến chống Pháp.",
            outline = "1. 7 câu đầu: Cơ sở hình thành tình đồng chí (cùng cảnh ngộ, lý tưởng, chia sẻ gian lao)\n2. 10 câu giữa: Biểu hiện sâu sắc (thấu hiểu tâm tư, san sẻ sốt rét, áo rách, nắm tay)\n3. 3 câu cuối: Biểu tượng \"Đầu súng trăng treo\" (hiện thực + lãng mạn)",
            explanation = "• Từ những người xa lạ (*nước mặn đồng chua, đất cày lên sỏi đá*), họ gắn kết bằng lý tưởng chung và chung chăn thành *\"đôi tri kỷ\"*.\n• Câu thơ thứ 7 *\"Đồng chí!\"* chỉ gồm 2 tiếng + dấu chấm than như một nốt nhạc vang lên kết tụ cảm xúc.\n• Hình ảnh **\"Đầu súng trăng treo\"**: *súng* (chiến đấu, hiện thực) hòa quyện *trăng* (hòa bình, lãng mạn) — biểu tượng bất hủ của thơ ca kháng chiến.",
            quotes = "\"Quê hương anh nước mặn đồng chua / Làng tôi nghèo đất cày lên sỏi đá\"\n\"Đứng cạnh bên nhau chờ giặc tới / Đầu súng trăng treo.\"",
            extraKeywords = "dong chi chinh huu dau sung trang treo nuoc man dong chua tinh dong chi bo doi lop 9"
        ),
        van(
            id = "van_09",
            level = "THCS",
            title = "Bài thơ về tiểu đội xe không kính – Phạm Tiến Duật",
            summary = "Vẻ đẹp hiên ngang, lạc quan, bất chấp bom đạn của người lính lái xe Trường Sơn (1969).",
            outline = "1. Hình ảnh độc đáo: Xe không kính (không đèn, không mui, thùng xe có xước)\n2. Tư thế hiên ngang, ung dung: \"Nhìn đất, nhìn trời, nhìn thẳng\"\n3. Tinh thần lạc quan, sôi nổi & tình đồng đội ấm áp (bếp Hoàng Cầm)\n4. Ý chí giải phóng miền Nam: \"Chỉ cần trong xe có một trái tim\"",
            explanation = "• Giọng thơ tự nhiên như lời nói thường, giàu chất văn xuôi nhưng vẫn đậm chất thơ hào sảng.\n• Nghệ thuật **hoán dụ** ở câu kết: *\"trái tim\"* tượng trưng cho lòng yêu nước, ý chí kiên cường của người lính — bù đắp cho mọi thiếu thốn vật chất của chiếc xe.",
            quotes = "\"Không có kính không phải vì xe không có kính / Bom giật bom rung kính vỡ đi rồi\"\n\"Xe vẫn chạy vì miền Nam phía trước: / Chỉ cần trong xe có một trái tim.\"",
            extraKeywords = "tieu doi xe khong kinh pham tien duat truong son trai tim hoan du lop 9"
        ),
        van(
            id = "van_10",
            level = "THCS",
            title = "Đoàn thuyền đánh cá – Huy Cận (1958)",
            summary = "Khúc tráng ca lao động hào hùng, tươi vui của ngư dân miền Bắc thời xây dựng CNXH.",
            outline = "1. Khổ 1–2: Cảnh đoàn thuyền ra khơi lúc hoàng hôn & tiếng hát hăng say\n2. Khổ 3–6: Cảnh đánh cá trên biển đêm kỳ vĩ, giàu đẹp (thiên nhiên hòa cùng con người)\n3. Khổ 7: Cảnh đoàn thuyền trở về trong bình minh rực rỡ",
            explanation = "• Bút pháp **lãng mạn, khoa trương & nhân hóa** (*mặt trời xuống biển như hòn lửa, sóng đã cài then đêm sập cửa*).\n• Con người lao động mang tầm vóc vũ trụ: *\"lái gió với buồm trăng\"*, *\"dàn đan thế trận\"*.\n• Kết cấu đầu cuối tương ứng (ra đi hoàng hôn – trở về bình minh) tạo nhịp điệu tuần hoàn tràn đầy niềm tin.",
            quotes = "\"Mặt trời xuống biển như hòn lửa / Sóng đã cài then, đêm sập cửa\"\n\"Câu hát căng buồm cùng gió khơi.\"",
            extraKeywords = "doan thuyen danh ca huy can mat troi xuong bien nhu hon lua lop 9"
        ),
        van(
            id = "van_11",
            level = "THCS",
            title = "Bếp lửa – Bằng Việt (1963)",
            summary = "Nỗi nhớ da diết và lòng biết ơn sâu nặng của người cháu phương xa dành cho bà.",
            outline = "1. Khổ 1: Hình ảnh bếp lửa khơi nguồn cảm xúc (\"một bếp lửa chờn vờn sương sớm\")\n2. Khổ 2–5: Hồi tưởng tuổi thơ gian khó bên bà (nạn đói 1945, khói hun nhèm mắt, tiếng tu hú, giặc đốt làng)\n3. Khổ 6: Suy ngẫm triết lý về bà và ngọn lửa niềm tin\n4. Khổ 7: Nỗi nhớ khôn nguôi khi cháu đã trưởng thành",
            explanation = "• Hình ảnh **bếp lửa** vừa là bếp thật (chờn vờn, ấp iu), vừa là **ẩn dụ** cho tình thương, sự tảo tần và **ngọn lửa** niềm tin bất diệt bà truyền cho cháu.\n• Kết hợp nhuần nhuyễn biểu cảm với tự sự, miêu tả và bình luận.",
            quotes = "\"Một bếp lửa chờn vờn sương sớm / Một bếp lửa ấp iu nồng đượm\"\n\"Nhóm niềm yêu thương, khoai sắn ngọt bùi...\"",
            extraKeywords = "bep lua bang viet tinh ba chau ngon lua nhom niem yeu thuong lop 9"
        ),
        van(
            id = "van_12",
            level = "THCS",
            title = "Ánh trăng – Nguyễn Duy (1978)",
            summary = "Lời tự nhắc nhở thấm thía về đạo lý \"uống nước nhớ nguồn\", thủy chung với quá khứ.",
            outline = "1. Khổ 1–2: Vầng trăng tri kỷ trong quá khứ tuổi thơ & chiến tranh\n2. Khổ 3: Khi về thành phố (ánh điện cửa gương) → vầng trăng thành \"người dưng\"\n3. Khổ 4: Tình huống bất ngờ (mất điện) → gặp lại trăng tròn\n4. Khổ 5–6: Cảm xúc \"rưng rưng\" & triết lý \"giật mình\" trước trăng tròn vành vạnh",
            explanation = "• Thể thơ 5 chữ, viết hoa duy nhất chữ đầu mỗi khổ như dòng tâm sự liền mạch.\n• **\"Trăng cứ tròn vành vạnh\"**: tượng trưng cho quá khứ nghĩa tình trọn vẹn, thủy chung, không đổi thay.\n• **\"Ánh trăng im phăng phắc / Đủ cho ta giật mình\"**: cái giật mình của lương tâm biết ăn năn, tự soi lại mình.",
            quotes = "\"Hồi nhỏ sống với đồng / với sông rồi với bể...\"\n\"Ánh trăng im phăng phắc / Đủ cho ta giật mình.\"",
            extraKeywords = "anh trang nguyen duy uong nuoc nho nguon giat minh nguoi dung lop 9"
        ),
        van(
            id = "van_13",
            level = "THCS",
            title = "Lặng lẽ Sa Pa – Nguyễn Thành Long (1970)",
            summary = "Ca ngợi những con người lao động thầm lặng cống hiến cho đất nước (anh thanh niên 27 tuổi).",
            outline = "Nhân vật trung tâm: Anh thanh niên làm khí tượng trên đỉnh Yên Sơn (2600m)\nPhẩm chất: Yêu nghề, có trách nhiệm | Lạc quan, sống gọn gàng, trồng hoa, đọc sách\n           Hiếu khách, chu đáo (tặng hoa, trà, làn trứng) | Khiêm tốn (giới thiệu người khác)\nNghệ thuật: Cốt truyện nhẹ nhàng, giàu chất thơ, điểm nhìn qua ông họa sĩ & cô kỹ sư",
            explanation = "• Anh thanh niên chỉ xuất hiện 30 phút qua cuộc gặp gỡ tình cờ nhưng tỏa sáng vẻ đẹp lý tưởng sống: *\"Khi ta làm việc, ta với công việc là đôi\"*.\n• Không chỉ một mình anh, đằng sau là cả một thế giới những người lặng lẽ cống hiến (ông kỹ sư vườn rau, anh cán bộ nghiên cứu sét).",
            quotes = "\"Mình sinh ra là gì, mình đẻ ở đâu, mình vì ai mà làm việc?\"\n\"Trong cái lặng im của Sa Pa... có những con người làm việc và lo nghĩ như vậy cho đất nước.\"",
            extraKeywords = "lang le sa pa nguyen thanh long anh thanh nien khi tuong yen son ong hoa si lop 9"
        ),
        van(
            id = "van_14",
            level = "THCS",
            title = "Chiếc lược ngà – Nguyễn Quang Sáng (1966)",
            summary = "Tình cha con sâu nặng, cảm động và éo le giữa ông Sáu và bé Thu trong chiến tranh.",
            outline = "1. Bé Thu trước khi nhận cha: Bướng bỉnh, từ chối gọi \"ba\" vì vết thẹo trên má ông Sáu\n2. Giây phút chia tay: Nghe bà ngoại giải thích → vỡ òa gọi \"Ba!\", ôm chặt hôn vết thẹo\n3. Ông Sáu ở chiến khu: Dồn hết tình thương khắc chiếc lược ngà (\"Yêu nhớ tặng Thu con của ba\")\n4. Chi tiết bi tráng: Ông Sáu hy sinh, trao lại cây lược cho bác Ba",
            explanation = "• **Vết thẹo** là chi tiết nghệ thuật thắt nút (chứng tích chiến tranh gây hiểu lầm) và mở nút (khiến tình yêu cha của bé Thu càng mãnh liệt).\n• **Chiếc lược ngà** trở thành kỷ vật thiêng liêng tượng trưng cho tình phụ tử bất diệt, không bom đạn nào chia cắt nổi.",
            quotes = "\"Ba... a... a... ba!\" — tiếng kêu xé ruột của bé Thu sau 8 năm xa cách.",
            extraKeywords = "chiec luoc nga nguyen quang sang ong sau be thu tinh cha con vet theo lop 9"
        ),
        van(
            id = "van_15",
            level = "THCS",
            title = "Làng – Kim Lân (1948)",
            summary = "Tình yêu làng Chợ Dầu hòa quyện sâu sắc với tình yêu nước của ông Hai thời kháng chiến.",
            outline = "1. Trước khi nghe tin dữ: Hay khoe làng, nhớ làng da diết khi đi tản cư\n2. Khi nghe tin làng theo giặc: Cổ họng nghẹn ắng, tủi hổ, đấu tranh nội tâm → \"Làng thì yêu thật, nhưng làng theo Tây mất rồi thì phải thù\"\n3. Khi tin được cải chính: Rạng rỡ, mua quà cho con, đi khoe \"Tây đốt nhà tôi rồi!\"",
            explanation = "• Kim Lân xây dựng **tình huống truyện thử thách tâm lý** cực kỳ đắt giá để làm nổi bật bước chuyển mới trong nhận thức của người nông dân Việt Nam: đặt tình yêu Tổ quốc lên trên tình yêu làng quê.",
            quotes = "\"Làng thì yêu thật, nhưng làng theo Tây mất rồi thì phải thù.\"",
            extraKeywords = "lang kim lan ong hai lang cho dau tinh yeu nuoc lop 9"
        ),
        van(
            id = "van_16",
            level = "THCS",
            title = "Sang thu – Hữu Thỉnh (1977)",
            summary = "Cảm nhận tinh tế lúc giao mùa hạ – thu và suy ngẫm sâu lắng về đời người.",
            outline = "1. Khổ 1: Tín hiệu thu về gần (hương ổi, gió se, sương chùng chình) — \"bỗng nhận ra\"\n2. Khổ 2: Không gian thu rộng mở (sông dềnh dàng, chim vội vã, đám mây vắt nửa mình)\n3. Khổ 3: Triết lý nhân sinh (nắng, mưa, sấm — hàng cây đứng tuổi)",
            explanation = "• Hai câu kết giàu **ý nghĩa ẩn dụ**: *\"sấm\"* là những vang động, thử thách bất thường của cuộc đời; *\"hàng cây đứng tuổi\"* là con người từng trải, đi qua gian khó nên càng vững vàng, điềm tĩnh.",
            quotes = "\"Bỗng nhận ra hương ổi / Phả vào trong gió se\"\n\"Sấm cũng bớt bất ngờ / Trên hàng cây đứng tuổi.\"",
            extraKeywords = "sang thu huu thinh huong oi gio se hang cay dung tuoi giao mua lop 9"
        ),
        van(
            id = "van_17",
            level = "THCS",
            title = "Viếng lăng Bác – Viễn Phương (1976)",
            summary = "Tấm lòng thành kính, xúc động và ước nguyện thiết tha của người con miền Nam viếng Bác.",
            outline = "1. Khổ 1: Cảm xúc ngoài lăng (hàng tre bát ngát — ẩn dụ phẩm chất Việt Nam)\n2. Khổ 2: Dòng người vào lăng (ẩn dụ \"mặt trời trong lăng rất đỏ\", \"tràng hoa\")\n3. Khổ 3: Trong lăng (Bác nằm trong giấc ngủ bình yên — nói giảm nói tránh)\n4. Khổ 4: Lúc rời lăng (điệp ngữ \"muốn làm\" con chim, đóa hoa, cây tre trung hiếu)",
            explanation = "• Kết cấu theo trình tự không gian – thời gian của cuộc vào lăng viếng Bác; đầu cuối tương ứng bằng hình ảnh **cây tre** (kiên cường → trung hiếu).\n• Giọng điệu trang nghiêm, sâu lắng, tha thiết.",
            quotes = "\"Ngày ngày mặt trời đi qua trên lăng / Thấy một mặt trời trong lăng rất đỏ.\"",
            extraKeywords = "vieng lang bac vien phuong hang tre mat troi trong lang lop 9"
        ),

        // ==================== TÁC PHẨM THPT TRỌNG TÂM (13) ====================
        van(
            id = "van_18",
            level = "THPT",
            title = "Tây Tiến – Quang Dũng (1948)",
            summary = "Nỗi nhớ da diết về thiên nhiên Tây Bắc hùng vĩ, thơ mộng và người lính Tây Tiến hào hoa, bi tráng.",
            outline = "1. Đoạn 1 (14 câu): Chặng đường hành quân gian khổ & thiên nhiên Tây Bắc dữ dội, mỹ lệ\n2. Đoạn 2 (8 câu): Đêm liên hoan văn nghệ & cảnh sông nước Châu Mộc huyền ảo\n3. Đoạn 3 (8 câu): Chân dung người lính Tây Tiến (lẫm liệt, hào hoa, cái chết bi tráng)\n4. Đoạn 4 (4 câu): Lời thề gắn bó vĩnh hằng với Tây Tiến",
            explanation = "• Hai cảm hứng chủ đạo: **Lãng mạn** (nâng đỡ tâm hồn, tô đậm vẻ đẹp kỳ vĩ) và **Bi tráng** (nói thẳng gian khổ, hy sinh nhưng không bi lụy: *\"áo bào thay chiếu\"*, *\"Sông Mã gầm lên khúc độc hành\"*).\n• Nghệ thuật phối thanh tài hoa (*\"Dốc lên khúc khuỷu... Heo hút cồn mây... Nhà ai Pha Luông mưa xa khơi\"* — thanh trắc hiểm trở chuyển sang toàn thanh bằng êm ả).",
            quotes = "\"Tây Tiến đoàn binh không mọc tóc / Quân xanh màu lá dữ oai hùm\"\n\"Chiến trường đi chẳng tiếc đời xanh / Áo bào thay chiếu anh về đất.\"",
            extraKeywords = "tay tien quang dung song ma bi trang lang man doan binh khong moc toc lop 12"
        ),
        van(
            id = "van_19",
            level = "THPT",
            title = "Việt Bắc – Tố Hữu (1954)",
            summary = "Đỉnh cao thơ trữ tình – chính trị: bản tình ca và hùng ca về nghĩa tình cách mạng thủy chung.",
            outline = "Kết cấu: Đối đáp \"Mình – Ta\" theo lối ca dao dân ca, thể thơ lục bát\n1. Khung cảnh chia tay bâng khuâng (\"Mình về mình có nhớ ta...\")\n2. Bức tranh tứ bình tuyệt đẹp (4 mùa Đông – Xuân – Hạ – Thu hòa thiên nhiên & con người)\n3. Khung cảnh Việt Bắc ra trận hào hùng (\"Những đường Việt Bắc của ta...\")",
            explanation = "• Đậm đà **tính dân tộc**: thể thơ lục bát, đại từ *mình – ta* ngọt ngào, điệp cấu trúc *\"Nhớ...\"*, ngôn ngữ giàu nhạc điệu.\n• **Bức tranh tứ bình** (10 câu): Đông (hoa chuối đỏ tươi), Xuân (mơ nở trắng rừng), Hạ (rừng phách đổ vàng), Thu (ánh trăng hòa bình) — mỗi mùa đều nổi bật bóng dáng con người lao động ân tình.",
            quotes = "\"Ta về, mình có nhớ ta / Ta về, ta nhớ những hoa cùng người\"\n\"Rừng xanh hoa chuối đỏ tươi / Đèo cao nắng ánh dao gài thắt lưng.\"",
            extraKeywords = "viet bac to huu buc tranh tu binh minh ta luc bat tinh dan toc lop 12"
        ),
        van(
            id = "van_20",
            level = "THPT",
            title = "Đất Nước – Nguyễn Khoa Điềm (1971)",
            summary = "Tư tưởng mới mẻ, sâu sắc: \"Đất Nước của Nhân dân\" (trích trường ca Mặt đường khát vọng).",
            outline = "1. Phần 1: Cảm nhận toàn diện về Đất Nước\n   • Chiều sâu thời gian (lịch sử, cổ tích, miếng trầu, hạt gạo)\n   • Chiều rộng không gian (nơi anh đến trường, em tắm, hò hẹn)\n   • Mối quan hệ riêng – chung (\"Trong anh và em hôm nay đều có một phần Đất Nước\")\n2. Phần 2: Tư tưởng cốt lõi \"Đất Nước của Nhân dân\"\n   • Nhân dân kiến tạo địa lý (hòn Vọng Phu, núi Bút non Nghiên, Ông Đốc, Bà Đen)\n   • Nhân dân làm nên lịch sử & văn hóa (\"Họ đã sống và chết / Giản dị và bình tâm\")",
            explanation = "• Giọng thơ **trữ tình – chính luận** kết hợp nhuần nhuyễn chất liệu **văn hóa dân gian** (ca dao, tục ngữ, cổ tích, truyền thuyết).\n• Chữ **Đất Nước** luôn viết hoa thể hiện sự trân trọng thiêng liêng; nhấn mạnh trách nhiệm thế hệ trẻ (*\"Em ơi em Đất Nước là máu xương của mình / Phải biết gắn bó và san sẻ\"*).",
            quotes = "\"Khi ta lớn lên Đất Nước đã có rồi / Đất Nước có trong những cái ngày xửa ngày xưa mẹ thường hay kể\"\n\"Đất Nước này là Đất Nước Nhân dân.\"",
            extraKeywords = "dat nuoc nguyen khoa diem mat duong khat vong cua nhan dan van hoa dan gian lop 12"
        ),
        van(
            id = "van_21",
            level = "THPT",
            title = "Sóng – Xuân Quỳnh (1967)",
            summary = "Khát vọng tình yêu mãnh liệt, thủy chung, vượt qua giới hạn hữu hạn của đời người.",
            outline = "Hình tượng song hành: \"Sóng\" và \"Em\" (khi phân đôi, khi hòa nhập)\n1. Khổ 1–2: Cung bậc đối cực của sóng & tâm trạng người phụ nữ khi yêu\n2. Khổ 3–4: Truy tìm cội nguồn bí ẩn của tình yêu (\"Em cũng không biết nữa\")\n3. Khổ 5–6: Nỗi nhớ da diết (ngày – đêm, trong mơ) & lòng thủy chung son sắt (phương anh)\n4. Khổ 7–9: Niềm tin cập bến, trăn trở trước thời gian & khát vọng hóa thân bất tử",
            explanation = "• Thể thơ **5 chữ**, không chia vần cứng nhắc, nhịp điệu biến hóa mô phỏng nhịp sóng vỗ miên man và nhịp đập trái tim.\n• Tình yêu trong thơ Xuân Quỳnh vừa **truyền thống** (thủy chung, dịu dàng) vừa **hiện đại** (chủ động: *\"sông không hiểu nổi mình / sóng tìm ra tận bể\"*).",
            quotes = "\"Dữ dội và dịu êm / Ồn ào và lặng lẽ\"\n\"Làm sao được tan ra / Thành trăm con sóng nhỏ / Giữa biển lớn tình yêu / Để ngàn năm còn vỗ.\"",
            extraKeywords = "song xuan quynh tinh yeu du doi va diu em thuy chung ngu ngon lop 12"
        ),
        van(
            id = "van_22",
            level = "THPT",
            title = "Vợ chồng A Phủ – Tô Hoài (1952)",
            summary = "Số phận bi thảm và sức sống tiềm tàng, mãnh liệt của người dân lao động Tây Bắc (Mị & A Phủ).",
            outline = "1. Nhân vật Mị:\n   • Quá khứ: Xinh đẹp, tài hoa (thổi sáo), hiếu thảo, yêu tự do\n   • Làm dâu gạt nợ nhà thống lý Pá Tra: Tê liệt tinh thần (\"lùi lũi như con rùa\")\n   • Đêm tình mùa xuân: Tiếng sáo + men rượu + gió rét → thức tỉnh khát vọng sống (bị trói)\n   • Đêm đông cắt dây trói cứu A Phủ: Giọt nước mắt → thương người, tự giải phóng mình\n2. Nhân vật A Phủ: Dũng cảm, yêu tự do, bị xử kiện oan, cùng Mị chạy tới Phiềng Sa",
            explanation = "• **Hai giá trị lớn**:\n  - *Hiện thực*: tố cáo ách áp bức của chúa đất phong kiến & thực dân (cường quyền + thần quyền).\n  - *Nhân đạo*: phát hiện, trân trọng **sức sống tiềm tàng** như hòn than hồng ủ dưới lớp tro tàn trong tâm hồn Mị.\n• Chi tiết **tiếng sáo** lặp lại nhiều lần dẫn dắt diễn biến tâm lý Mị cực kỳ tinh tế.",
            quotes = "\"Ở lâu trong cái khổ, Mị quen khổ rồi.\"\n\"Cắt dây mây cởi trói cho A Phủ\" — hành động táo bạo mở ra con đường tự do.",
            extraKeywords = "vo chong a phu to hoai nhan vat mi dem tinh mua xuan dem dong cat day troi thong ly pa tra suc song tiem tang lop 12"
        ),
        van(
            id = "van_23",
            level = "THPT",
            title = "Vợ nhặt – Kim Lân (1945/1954)",
            summary = "Ánh sáng tình người và khát vọng hạnh phúc lấp lánh giữa thảm cảnh nạn đói năm 1945.",
            outline = "Tình huống truyện: Độc đáo, éo le, vừa bi vừa hài — Tràng \"nhặt\" được vợ chỉ nhờ 4 bát bánh đúc\n1. Tràng: Nghèo, thô kệch nhưng nhân hậu → sau khi có vợ trở nên trưởng thành, yêu đời\n2. Người vợ nhặt: Bề ngoài chao chát vì cái đói → về nhà chồng thành nàng dâu hiền hậu, đảm đang\n3. Bà cụ Tứ: Ngạc nhiên → xót xa → bao dung, thắp lên niềm tin (nồi \"chè khoán\" cám)\n4. Kết mở: Hình ảnh \"lá cờ đỏ\" và đoàn người phá kho thóc Nhật",
            explanation = "• Nhan đề **\"Vợ nhặt\"**: gợi sự rẻ rúng của thân phận con người trong nạn đói (*nhặt* như cọng rơm, cọng rác).\n• Tư tưởng nhân đạo sâu sắc của Kim Lân: *\"Trong bất kỳ hoàn cảnh khốn cùng nào, con người vẫn khao khát sống, khao khát yêu thương và hướng về tương lai tươi sáng.\"*",
            quotes = "\"Ngoài đình không khí nặng mùi ẩm thối của rác rưởi và mùi gây của xác người.\"\n\"Bữa cơm ngày đói trông thật thảm hại... nhưng không khí ấm áp, chan chứa tình người.\"",
            extraKeywords = "vo nhat kim lan trang ba cu tu thi nan doi 1945 banh duc che khoan tinh huong truyen lop 12"
        ),
        van(
            id = "van_24",
            level = "THPT",
            title = "Chiếc thuyền ngoài xa – Nguyễn Minh Châu (1983)",
            summary = "Chiêm nghiệm sâu sắc về cách nhìn đa diện cuộc sống và mối quan hệ giữa nghệ thuật với đời thực.",
            outline = "1. Hai phát hiện của nghệ sĩ Phùng:\n   • Phát hiện 1: Bức tranh mực tàu \"đắt trời cho\" — chiếc thuyền trong sương sớm\n   • Phát hiện 2: Sự thật phũ phàng — người chồng đánh vợ dã man trên bãi biển\n2. Câu chuyện ở tòa án huyện & người đàn bà hàng chài:\n   • Không bỏ chồng vì cần người chèo chống khi phong ba, vì con cái (tình mẫu tử sâu nặng)\n3. Tấm ảnh lịch cuối truyện: Vẫn thấy màu hồng ánh sương mai & bóng người đàn bà bước ra",
            explanation = "• Bài học **nhận thức**: Đừng nhìn cuộc đời và con người một cách đơn giản, phiến diện từ xa; phải bước vào bên trong mới thấy hết góc khuất và phẩm chất cao đẹp.\n• Bài học **nghệ thuật**: Nghệ thuật chân chính không thể tách rời hiện thực và phải \"vì con người\".",
            quotes = "\"Một bức tranh mực tàu của một danh họa thời cổ.\"\n\"Đàn bà ở thuyền chúng tôi phải sống cho con chứ không thể sống cho mình...\"",
            extraKeywords = "chiec thuyen ngoai xa nguyen minh chau phung dau nguoi dan ba hang chai hai phat hien lop 12"
        ),
        van(
            id = "van_25",
            level = "THPT",
            title = "Người lái đò Sông Đà – Nguyễn Tuân (1960)",
            summary = "Tùy bút tài hoa khắc họa Sông Đà hung bạo – trữ tình và ông lái đò như một \"nghệ sĩ\" lao động.",
            outline = "1. Hình tượng con Sông Đà (2 nét tính cách đối lập):\n   • Hung bạo: Đá bờ sông dựng vách thành, mặt ghềnh Hát Loóng, hút nước, thác đá & 3 trùng vi thạch trận\n   • Trữ tình: Dáng sông như \"áng tóc trữ tình\", màu nước biến đổi theo mùa (xuân xanh ngọc bích, thu lừ lừ chín đỏ), bờ sông hoang sơ\n2. Ông lái đò: Ngoại hình từng trải, trí dũng song toàn, nắm chắc binh pháp thần sông → phong thái ung dung của người nghệ sĩ",
            explanation = "• Phong cách Nguyễn Tuân: **tài hoa, uyên bác**, vận dụng tri thức liên ngành (quân sự, điện ảnh, hội họa, thể thao, âm nhạc), câu văn giàu nhịp điệu và phép so sánh táo bạo.",
            quotes = "\"Con sông Đà tuôn dài tuôn dài như một áng tóc trữ tình.\"\n\"Hùng vĩ của sông Đà không phải chỉ có thác đá...\"",
            extraKeywords = "nguoi lai do song da nguyen tuan hung bao tru tinh trung vi thach tran ang toc tru tinh lop 12"
        ),
        van(
            id = "van_26",
            level = "THPT",
            title = "Ai đã đặt tên cho dòng sông? – Hoàng Phủ Ngọc Tường",
            summary = "Vẻ đẹp đa dạng của sông Hương (thủy trình, lịch sử, văn hóa, thi ca) và tình yêu xứ Huế.",
            outline = "1. Thủy trình sông Hương:\n   • Thượng nguồn: \"Bản trường ca của rừng già\", \"cô gái Di-gan phóng khoáng\"\n   • Ngoại vi Huế: \"Người gái đẹp nằm ngủ mơ màng\", uốn lượn mềm mại\n   • Trong lòng Huế: \"Điệu slow tình cảm\", vui tươi hẳn lên, lưu luyến khi rời kinh thành\n2. Sông Hương trong lịch sử (dòng sông biên thùy, anh hùng) & văn hóa/thi ca (âm nhạc Huế, thơ Kiều)",
            explanation = "• Bút ký giàu **chất trí tuệ và chất thơ**, kết hợp nhân hóa – liên tưởng lãng mạn (xem sông Hương như người tình thủy chung của cố đô Huế).",
            quotes = "\"Đấy cũng chính là điệu slow tình cảm dành riêng cho Huế.\"",
            extraKeywords = "ai da dat ten cho dong song hoang phu ngoc tuong song huong hue dieu slow lop 12"
        ),
        van(
            id = "van_27",
            level = "THPT",
            title = "Tuyên ngôn Độc lập – Hồ Chí Minh (2/9/1945)",
            summary = "Áng văn chính luận mẫu mực tuyên bố nền độc lập tự do của nước Việt Nam Dân chủ Cộng hòa.",
            outline = "1. Cơ sở pháp lý: Trích Tuyên ngôn Độc lập Mỹ (1776) & Tuyên ngôn Nhân quyền Pháp (1791) → suy rộng ra quyền các dân tộc\n2. Cơ sở thực tiễn: Tố cáo tội ác thực dân Pháp (chính trị, kinh tế, 2 lần bán nước cho Nhật) + khẳng định cuộc đấu tranh chính nghĩa của ta\n3. Lời tuyên bố độc lập & ý chí bảo vệ chủ quyền sắt đá",
            explanation = "• Nghệ thuật lập luận **\"gậy ông đập lưng ông\"** sắc bén, chặt chẽ; chứng cứ xác thực; ngôn ngữ đanh thép, giàu cảm xúc.",
            quotes = "\"Nước Việt Nam có quyền hưởng tự do và độc lập, và sự thật đã thành một nước tự do độc lập.\"",
            extraKeywords = "tuyen ngon doc lap ho chi minh van chinh luan 2 thang 9 1945 lop 12"
        ),
        van(
            id = "van_28",
            level = "THPT",
            title = "Chí Phèo – Nam Cao (1941)",
            summary = "Bi kịch bị cự tuyệt quyền làm người của người nông dân lương thiện trước Cách mạng.",
            outline = "1. Tiếng chửi mở đầu: Nỗi cô đơn tuyệt vọng, không ai thèm đáp\n2. Quá trình tha hóa: Canh điền lương thiện → bị Bá Kiến đẩy vào tù → thành \"con quỷ dữ làng Vũ Đại\"\n3. Sự thức tỉnh (gặp Thị Nở & bát cháo hành): Nghe âm thanh đời sống, khao khát lương thiện\n4. Bi kịch bị cự tuyệt (bà cô Thị Nở cấm) → giết Bá Kiến & tự sát",
            explanation = "• Chi tiết **bát cháo hành** của Thị Nở là biểu tượng của tình yêu thương mộc mạc, khơi dậy bản chất lương thiện tưởng đã chết trong Chí Phèo.\n• Câu hỏi nhức nhối: *\"Ai cho tao lương thiện?\"* — đỉnh cao giá trị hiện thực & nhân đạo của Nam Cao.",
            quotes = "\"Tao muốn làm người lương thiện... Ai cho tao lương thiện?\"",
            extraKeywords = "chi pheo nam cao thi no ba kien bat chao hanh bi kich luong thien lang vu dai lop 11"
        ),
        van(
            id = "van_29",
            level = "THPT",
            title = "Vội vàng – Xuân Diệu (1938)",
            summary = "Tuyên ngôn sống mãnh liệt, yêu đời cuồng nhiệt và quý trọng từng khoảnh khắc tuổi trẻ.",
            outline = "1. Đoạn 1 (13 câu): Khát vọng táo bạo \"tắt nắng, buộc gió\" & bức tranh thiên đường trên mặt đất\n2. Đoạn 2 (16 câu): Nỗi âu lo trước thời gian tuyến tính một đi không trở lại (\"Xuân đương tới nghĩa là xuân đương qua\")\n3. Đoạn 3 (còn lại): Lời giục giã sống vội vàng, tận hưởng trọn vẹn tuổi xuân",
            explanation = "• Quan niệm thẩm mỹ mới mẻ: lấy **con người giữa mùa xuân tuổi trẻ** làm chuẩn mực cái đẹp (*\"Tháng giêng ngon như một cặp môi gần\"*).\n• Điệp từ *\"ta muốn\"*, loạt động từ mạnh tăng tiến (*ôm, riết, say, thâu, cắn*).",
            quotes = "\"Tôi muốn tắt nắng đi / Cho màu đừng nhạt mất\"\n\"Hỡi xuân hồng, ta muốn cắn vào ngươi!\"",
            extraKeywords = "voi vang xuan dieu tho moi tat nang buoc gio xuan hong lop 11"
        ),
        van(
            id = "van_30",
            level = "THPT",
            title = "Đây thôn Vĩ Dạ (Hàn Mặc Tử) & Tràng giang (Huy Cận)",
            summary = "Hai đỉnh cao Thơ mới: niềm khát khao giao cảm với đời và nỗi sầu vũ trụ mang tình yêu quê hương.",
            outline = "Đây thôn Vĩ Dạ: 1. Vườn Vĩ Dạ ban mai (nắng hàng cau, lá trúc che ngang) | 2. Sông Hương đêm trăng (thuyền chở trăng) | 3. Bóng người xa xăm (\"Ai biết tình ai có đậm đà?\")\nTràng giang: 1. Sóng gợn buồn điệp điệp | 2. Cồn nhỏ gió đìu hiu | 3. Bèo dạt không cầu đò | 4. Hoàng hôn nhớ nhà (\"Không khói hoàng hôn cũng nhớ nhà\")",
            explanation = "• **Đây thôn Vĩ Dạ**: Bức tranh ngoại cảnh hóa tâm cảnh, đượm buồn chia lìa nhưng vẫn cháy bỏng tình yêu đời, yêu người của Hàn Mặc Tử.\n• **Tràng giang**: Vẻ đẹp **cổ điển** (thất ngôn, tứ thơ Đường) hòa cùng **hiện đại** (cái tôi cô đơn, nỗi nhớ quê hương đất nước thầm kín).",
            quotes = "\"Sao anh không về chơi thôn Vĩ? / Nhìn nắng hàng cau nắng mới lên.\"\n\"Lớp lớp mây cao đùn núi bạc / Chim nghiêng cánh nhỏ: bóng chiều sa.\"",
            extraKeywords = "day thon vi da han mac tu trang giang huy can tho moi nang hang cau song gon lop 11"
        ),
    )
}
