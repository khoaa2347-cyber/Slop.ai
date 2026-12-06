package com.example.data.local

import com.example.core.TextNormalizer

object KnowledgeSeedData {

    private fun entry(
        id: String,
        subject: String,
        level: String,
        title: String,
        summary: String,
        formula: String,
        explanation: String,
        example: String,
        extraKeywords: String,
    ): KnowledgeEntity = KnowledgeEntity(
        id = id,
        subject = subject,
        level = level,
        title = title,
        summary = summary,
        formula = formula,
        explanation = explanation,
        example = example,
        keywordsNormalized = TextNormalizer.normalize("$title $summary $formula $extraKeywords"),
    )

    fun buildEntries(): List<KnowledgeEntity> = listOf(
        // ==================== TOÁN HỌC ====================
        entry(
            id = "toan_01",
            subject = "TOAN",
            level = "Cơ bản",
            title = "7 Hằng đẳng thức đáng nhớ",
            summary = "Các công thức khai triển và phân tích đa thức thành nhân tử nền tảng.",
            formula = "(a + b)² = a² + 2ab + b²\n(a - b)² = a² - 2ab + b²\na² - b² = (a - b)(a + b)\n(a + b)³ = a³ + 3a²b + 3ab² + b³\n(a - b)³ = a³ - 3a²b + 3ab² - b³\na³ + b³ = (a + b)(a² - ab + b²)\na³ - b³ = (a - b)(a² + ab + b²)",
            explanation = "Dùng để rút gọn biểu thức, tính nhanh, chứng minh bất đẳng thức và giải phương trình bậc cao bằng cách đặt nhân tử chung.",
            example = "Tính nhanh 99² = (100 - 1)² = 10000 - 200 + 1 = 9801.\nPhân tích x³ - 8 = (x - 2)(x² + 2x + 4).",
            extraKeywords = "hang dang thuc khai trien binh phuong lap phuong da thuc lop 8"
        ),
        entry(
            id = "toan_02",
            subject = "TOAN",
            level = "Cơ bản",
            title = "Phương trình bậc hai & Hệ thức Vi-ét",
            summary = "Công thức nghiệm tổng quát, biệt thức Delta và liên hệ giữa tổng - tích hai nghiệm.",
            formula = "ax² + bx + c = 0 (a ≠ 0)\nΔ = b² - 4ac\n• Δ > 0: x₁,₂ = (-b ± √Δ) / (2a)\n• Δ = 0: x₁ = x₂ = -b / (2a)\n• Δ < 0: Vô nghiệm thực (có 2 nghiệm phức)\nVi-ét: x₁ + x₂ = -b/a ; x₁·x₂ = c/a",
            explanation = "Khi b = 2b', dùng Δ' = b'² - ac để tính gọn hơn. Hệ thức Vi-ét giúp nhẩm nghiệm nhanh (nếu a+b+c=0 thì x₁=1, x₂=c/a; nếu a-b+c=0 thì x₁=-1, x₂=-c/a) và giải bài toán tham số m.",
            example = "Giải x² - 5x + 6 = 0:\nΔ = (-5)² - 4·1·6 = 1 > 0\nx₁ = (5 - 1)/2 = 2 ; x₂ = (5 + 1)/2 = 3.\n(Kiểm tra Vi-ét: 2+3=5, 2·3=6).",
            extraKeywords = "phuong trinh bac 2 delta viet nghiem kep nham nghiem toan 9 10"
        ),
        entry(
            id = "toan_03",
            subject = "TOAN",
            level = "Cơ bản",
            title = "Hệ thức lượng giác cơ bản & Công thức cộng",
            summary = "Các đẳng thức sin, cos, tan, cot và công thức nhân đôi, hạ bậc.",
            formula = "sin²x + cos²x = 1 ; tan x · cot x = 1\n1 + tan²x = 1/cos²x ; 1 + cot²x = 1/sin²x\nsin(a ± b) = sin a cos b ± cos a sin b\ncos(a ± b) = cos a cos b ∓ sin a sin b\nsin 2x = 2 sin x cos x\ncos 2x = cos²x - sin²x = 2cos²x - 1 = 1 - 2sin²x\nsin²x = (1 - cos 2x)/2 ; cos²x = (1 + cos 2x)/2",
            explanation = "Mẹo nhớ: 'Sin thì sin cos cos sin, Cos thì cos cos sin sin dấu trừ'. Công thức hạ bậc cực kỳ quan trọng khi tính tích phân lượng giác.",
            example = "Tính sin 75° = sin(45° + 30°) = (√2/2)(√3/2) + (√2/2)(1/2) = (√6 + √2)/4.",
            extraKeywords = "luong giac sin cos tan cot nhan doi ha bac goc cung toan 10 11"
        ),
        entry(
            id = "toan_04",
            subject = "TOAN",
            level = "Nâng cao",
            title = "Bảng đạo hàm & Quy tắc tính đạo hàm",
            summary = "Đạo hàm hàm sơ cấp, hàm hợp và quy tắc tổng, tích, thương.",
            formula = "(C)' = 0 ; (xⁿ)' = n·xⁿ⁻¹ ; (√x)' = 1/(2√x)\n(eˣ)' = eˣ ; (aˣ)' = aˣ·ln a\n(ln x)' = 1/x ; (logₐ x)' = 1/(x·ln a)\n(sin x)' = cos x ; (cos x)' = -sin x\n(tan x)' = 1/cos²x ; (cot x)' = -1/sin²x\n(u·v)' = u'v + uv' ; (u/v)' = (u'v - uv')/v²\nHàm hợp: [f(u)]' = f'(u)·u'",
            explanation = "Đạo hàm biểu thị tốc độ biến thiên tức thời và hệ số góc tiếp tuyến của đồ thị hàm số. Dùng để khảo sát đồng biến, nghịch biến và cực trị.",
            example = "Tính đạo hàm y = (2x + 1)³:\ny' = 3(2x + 1)² · (2x + 1)' = 6(2x + 1)².",
            extraKeywords = "dao ham ham hop tiep tuyen cuc tri giai tich toan 11 12"
        ),
        entry(
            id = "toan_05",
            subject = "TOAN",
            level = "Nâng cao",
            title = "Bảng nguyên hàm & Tích phân cơ bản",
            summary = "Công thức nguyên hàm, tích phân từng phần và ứng dụng diện tích - thể tích.",
            formula = "∫ xⁿ dx = xⁿ⁺¹/(n+1) + C (n ≠ -1)\n∫ (1/x) dx = ln|x| + C\n∫ eˣ dx = eˣ + C ; ∫ aˣ dx = aˣ/ln a + C\n∫ sin x dx = -cos x + C ; ∫ cos x dx = sin x + C\nTừng phần: ∫ u dv = u·v - ∫ v du\nDiện tích: S = ∫ₐᵇ |f(x) - g(x)| dx\nThể tích tròn xoay (Ox): V = π ∫ₐᵇ [f(x)]² dx",
            explanation = "Thứ tự ưu tiên đặt u khi tích phân từng phần: 'Nhất lô, nhì đa, tam lượng, tứ mũ' (logarit → đa thức → lượng giác → mũ).",
            example = "∫₀¹ (3x² + 2x) dx = [x³ + x²]₀¹ = (1 + 1) - 0 = 2.",
            extraKeywords = "nguyen ham tich phan tung phan doi bien dien tich the tich toan 12"
        ),
        entry(
            id = "toan_06",
            subject = "TOAN",
            level = "Cơ bản",
            title = "Mũ và Logarit",
            summary = "Các quy tắc biến đổi lũy thừa, logarit và đổi cơ số.",
            formula = "aᵐ·aⁿ = aᵐ⁺ⁿ ; aᵐ/aⁿ = aᵐ⁻ⁿ ; (aᵐ)ⁿ = aᵐⁿ\nlogₐ(b·c) = logₐ b + logₐ c\nlogₐ(b/c) = logₐ b - logₐ c\nlogₐ(bᵏ) = k·logₐ b ; log_(aᵏ)(b) = (1/k)·logₐ b\nĐổi cơ số: logₐ b = ln b / ln a = log_c b / log_c a",
            explanation = "Điều kiện xác định của logₐ b là: cơ số a > 0, a ≠ 1 và biểu thức b > 0.",
            example = "Tính log₂ 8 + log₂ 4 = log₂ 32 = 5 (hoặc 3 + 2 = 5).",
            extraKeywords = "logarit mu luy thua ln log doi co so toan 11 12"
        ),
        entry(
            id = "toan_07",
            subject = "TOAN",
            level = "Cơ bản",
            title = "Hình học phẳng & Không gian (Diện tích, Thể tích)",
            summary = "Tổng hợp công thức tam giác, hình tròn, khối chóp, lăng trụ, nón, trụ, cầu.",
            formula = "Tam giác: S = ½a·h = ½ab·sin C = √[p(p-a)(p-b)(p-c)]\nPytago: a² + b² = c²\nHình tròn: C = 2πr ; S = πr²\nKhối chóp / Nón: V = ⅓ · S_đáy · h\nLăng trụ / Trụ: V = S_đáy · h\nHình cầu: S = 4πr² ; V = (4/3)πr³",
            explanation = "Trong công thức Heron, p = (a+b+c)/2 là nửa chu vi tam giác. Định lý Cosin: c² = a² + b² - 2ab·cos C.",
            example = "Hình chóp đáy vuông cạnh 4 cm, cao 6 cm:\nV = ⅓ · 4² · 6 = 32 cm³.",
            extraKeywords = "hinh hoc dien tich the tich pytago heron hinh chop hinh cau hinh tru non"
        ),
        entry(
            id = "toan_08",
            subject = "TOAN",
            level = "Nâng cao",
            title = "Tổ hợp, Chỉnh hợp, Hoán vị & Xác suất",
            summary = "Quy tắc đếm, nhị thức Newton và công thức xác suất cổ điển.",
            formula = "Hoán vị: Pₙ = n!\nChỉnh hợp (có thứ tự): Aₙᵏ = n! / (n - k)!\nTổ hợp (không thứ tự): Cₙᵏ = n! / [k!(n - k)!]\nNhị thức Newton: (a + b)ⁿ = Σ Cₙᵏ · aⁿ⁻ᵏ · bᵏ\nXác suất: P(A) = n(A) / n(Ω) ; P(Ā) = 1 - P(A)\nBayes: P(A|B) = P(B|A)·P(A) / P(B)",
            explanation = "Phân biệt nhanh: nếu đổi chỗ các phần tử tạo ra cách chọn MỚI thì dùng Chỉnh hợp (A); không tạo ra cách mới thì dùng Tổ hợp (C).",
            example = "Chọn 2 học sinh từ 5 học sinh làm trực nhật (không phân biệt chức vụ):\nC₅² = 5! / (2!·3!) = 10 cách.",
            extraKeywords = "to hop chinh hop hoan vi xac suat newton giai thua bayes"
        ),
        entry(
            id = "toan_09",
            subject = "TOAN",
            level = "Nâng cao",
            title = "Bất đẳng thức Cauchy (AM-GM) & Bunhiacopxki",
            summary = "Hai bất đẳng thức kinh điển để tìm giá trị lớn nhất, nhỏ nhất.",
            formula = "AM-GM (a, b ≥ 0): (a + b)/2 ≥ √(ab)\n3 số (a,b,c ≥ 0): (a + b + c)/3 ≥ ∛(abc)\nBunhiacopxki: (a² + b²)(x² + y²) ≥ (ax + by)²",
            explanation = "Dấu '=' của AM-GM xảy ra khi các số bằng nhau (a = b). Dấu '=' của Bunhiacopxki xảy ra khi a/x = b/y.",
            example = "Tìm GTNN của P = x + 4/x với x > 0:\nP ≥ 2√(x · 4/x) = 4. Dấu '=' khi x = 2.",
            extraKeywords = "bat dang thuc cauchy am gm bunhiacopxki gtln gtnn min max"
        ),
        entry(
            id = "toan_10",
            subject = "TOAN",
            level = "Nâng cao",
            title = "Số phức (Đại số & Lượng giác)",
            summary = "Đơn vị ảo i, môđun, số phức liên hợp và công thức Moivre.",
            formula = "z = a + bi (i² = -1)\nSố phức liên hợp: z̄ = a - bi\nMôđun: |z| = √(a² + b²) ; z·z̄ = a² + b²\nDạng lượng giác: z = r(cos φ + i sin φ)\nMoivre: zⁿ = rⁿ(cos nφ + i sin nφ)",
            explanation = "Để chia hai số phức z₁/z₂, nhân cả tử và mẫu với số phức liên hợp của mẫu (z̄₂).",
            example = "Cho z = 3 + 4i → |z| = √(9 + 16) = 5 ; z̄ = 3 - 4i.",
            extraKeywords = "so phuc modun lien hop don vi ao moivre toan 12"
        ),

        // ==================== VẬT LÝ ====================
        entry(
            id = "ly_01",
            subject = "LY",
            level = "Cơ bản",
            title = "Động học: Chuyển động thẳng biến đổi đều & Rơi tự do",
            summary = "Các phương trình vận tốc, quãng đường và công thức độc lập thời gian.",
            formula = "v = v₀ + a·t\ns = v₀·t + ½a·t²\nv² - v₀² = 2·a·s\nRơi tự do (v₀ = 0, a = g ≈ 9,8 m/s²):\nv = g·t ; h = ½g·t² ; v = √(2gh)",
            explanation = "Nhanh dần đều khi a·v > 0; chậm dần đều khi a·v < 0. Đổi đơn vị: 1 m/s = 3,6 km/h.",
            example = "Vật rơi tự do từ độ cao 45 m (g = 10 m/s²):\nt = √(2h/g) = √9 = 3 s ; v = 10·3 = 30 m/s.",
            extraKeywords = "dong hoc van toc gia toc quang duong roi tu do vat ly 10"
        ),
        entry(
            id = "ly_02",
            subject = "LY",
            level = "Cơ bản",
            title = "Ba định luật Newton & Các lực cơ học",
            summary = "Nền tảng động lực học: quán tính, F = ma, phản lực, ma sát, hấp dẫn.",
            formula = "Định luật II: F⃗_hl = m·a⃗\nĐịnh luật III: F⃗_AB = -F⃗_BA\nTrọng lực: P = m·g\nMa sát trượt: F_ms = μ·N\nĐàn hồi (Hooke): F_đh = k·|Δl|\nVạn vật hấp dẫn: F = G·(m₁m₂)/r² (G = 6,67×10⁻¹¹)",
            explanation = "Luôn phân tích đầy đủ lực tác dụng lên vật, chọn hệ trục Oxy (thường Ox theo hướng chuyển động) rồi chiếu phương trình F⃗_hl = m·a⃗.",
            example = "Kéo vật 5 kg bằng lực ngang 20 N, ma sát 5 N:\na = (20 - 5) / 5 = 3 m/s².",
            extraKeywords = "newton dinh luat luc ma sat dan hoi hooke trong luc hap dan ly 10"
        ),
        entry(
            id = "ly_03",
            subject = "LY",
            level = "Cơ bản",
            title = "Công, Công suất & Định luật bảo toàn cơ năng",
            summary = "Tính công cơ học, động năng, thế năng và bảo toàn động lượng.",
            formula = "Công: A = F·s·cos α (J)\nCông suất: P = A / t = F·v (W)\nĐộng năng: W_đ = ½m·v²\nThế năng trọng trường: W_t = m·g·h\nCơ năng: W = W_đ + W_t = const (khi không có ma sát)\nĐộng lượng: p⃗ = m·v⃗",
            explanation = "Định lý động năng: ΔW_đ = W_đ2 - W_đ1 = A_ngoại lực. Nếu có ma sát, độ biến thiên cơ năng bằng công lực ma sát.",
            example = "Vật 2 kg chạy với v = 4 m/s → W_đ = ½·2·4² = 16 J.",
            extraKeywords = "cong suat dong nang the nang co nang bao toan dong luong ly 10"
        ),
        entry(
            id = "ly_04",
            subject = "LY",
            level = "Cơ bản",
            title = "Điện học: Định luật Ôm, Công suất & Ghép điện trở",
            summary = "Mạch điện một chiều, định luật Jun-Lenxơ và điện trở tương đương.",
            formula = "Định luật Ôm: I = U / R ; Toàn mạch: I = E / (R + r)\nNối tiếp: R_tđ = R₁ + R₂ ; I = I₁ = I₂ ; U = U₁ + U₂\nSong song: 1/R_tđ = 1/R₁ + 1/R₂ ; U = U₁ = U₂\nCông suất: P = U·I = I²R = U²/R\nNhiệt lượng (Jun-Lenxơ): Q = I²·R·t",
            explanation = "1 kWh (1 số điện) = 3.600.000 J = 3,6 MJ. Định luật Cu-lông cho điện tích điểm: F = k·|q₁q₂|/(ε·r²) với k = 9×10⁹.",
            example = "Hai điện trở 6 Ω và 3 Ω mắc song song:\nR_tđ = (6·3)/(6+3) = 2 Ω.",
            extraKeywords = "dien hoc om ohm dien tro noi tiep song song cong suat jun lenxo culong ly 9 11"
        ),
        entry(
            id = "ly_05",
            subject = "LY",
            level = "Nâng cao",
            title = "Dao động điều hòa & Con lắc (Lò xo, Đơn)",
            summary = "Phương trình li độ, vận tốc, gia tốc và chu kỳ con lắc.",
            formula = "x = A·cos(ωt + φ)\nv = -ωA·sin(ωt + φ) ; a = -ω²x\nĐộc lập thời gian: A² = x² + (v/ω)²\nCon lắc lò xo: ω = √(k/m) ; T = 2π√(m/k)\nCon lắc đơn: ω = √(g/l) ; T = 2π√(l/g)\nCơ năng: W = ½kA² = ½mω²A²",
            explanation = "Vận tốc sớm pha π/2 so với li độ; gia tốc ngược pha với li độ. Tại VTCB (x=0): |v|_max = ωA, a = 0. Tại biên (|x|=A): v = 0, |a|_max = ω²A.",
            example = "Con lắc đơn dài l = 1 m tại g = π² ≈ 9,87 m/s²:\nT = 2π√(1/π²) = 2 giây.",
            extraKeywords = "dao dong dieu hoa con lac lo xo con lac don chu ky tan so ly 11 12"
        ),
        entry(
            id = "ly_06",
            subject = "LY",
            level = "Nâng cao",
            title = "Sóng cơ, Giao thoa & Sóng ánh sáng (Y-âng)",
            summary = "Bước sóng, điều kiện cực đại giao thoa và khoảng vân.",
            formula = "Bước sóng: λ = v·T = v / f\nGiao thoa (2 nguồn cùng pha): Cực đại d₂ - d₁ = kλ\nSóng dừng (2 đầu cố định): l = k·(λ/2)\nThí nghiệm Y-âng: Khoảng vân i = λ·D / a\nVân sáng: x_s = k·i ; Vân tối: x_t = (k + 0,5)·i",
            explanation = "Ánh sáng khả kiến có bước sóng từ 380 nm (tím) đến 760 nm (đỏ). Chiết suất n = c/v (c = 3×10⁸ m/s).",
            example = "λ = 0,6 μm, D = 2 m, a = 1 mm → i = (0,6·2)/1 = 1,2 mm.",
            extraKeywords = "song co giao thoa buoc song song dung khe young khoang van anh sang ly 11 12"
        ),
        entry(
            id = "ly_07",
            subject = "LY",
            level = "Nâng cao",
            title = "Nhiệt học & Khí lý tưởng (Clapeyron - Mendeleev)",
            summary = "Nhiệt lượng, phương trình trạng thái khí lý tưởng và nguyên lý I NĐLH.",
            formula = "Q = m·c·ΔT ; Nóng chảy: Q = λ·m ; Hóa hơi: Q = L·m\nKhí lý tưởng: p·V / T = const\np·V = n·R·T (R = 8,31 J/mol·K hoặc 0,082 atm·L/mol·K)\nNguyên lý I NĐLH: ΔU = A + Q\nNhiệt độ Kelvin: T(K) = t(°C) + 273",
            explanation = "Qui ước dấu ΔU = A + Q: hệ nhận nhiệt Q > 0, truyền nhiệt Q < 0; hệ nhận công A > 0, thực hiện công A < 0.",
            example = "Đun 2 kg nước (c = 4200 J/kg·K) từ 20°C lên 100°C:\nQ = 2 · 4200 · 80 = 672.000 J = 672 kJ.",
            extraKeywords = "nhiet hoc khi ly tuong clapeyron nhiet luong kelvin noi nang ly 12"
        ),
        entry(
            id = "ly_08",
            subject = "LY",
            level = "Nâng cao",
            title = "Lượng tử ánh sáng & Vật lý hạt nhân (Einstein)",
            summary = "Năng lượng photon, quang điện, độ hụt khối và định luật phóng xạ.",
            formula = "Năng lượng photon: ε = h·f = h·c / λ\n(h = 6,625×10⁻³⁴ J·s ; 1 eV = 1,6×10⁻¹⁹ J)\nHệ thức Einstein: E = m·c²\nĐộ hụt khối: Δm = Z·m_p + (A-Z)·m_n - m_X\nNăng lượng liên kết: W_lk = Δm·c²\nPhóng xạ: N = N₀ · 2^(-t/T) = N₀ · e^(-λt)",
            explanation = "Điều kiện xảy ra hiện tượng quang điện: λ ≤ λ₀ (với λ₀ = hc/A là giới hạn quang điện).",
            example = "Chất phóng xạ có T = 10 ngày. Sau 30 ngày (3 chu kỳ), lượng còn lại là N₀/2³ = 12,5%.",
            extraKeywords = "luong tu photon quang dien hat nhan einstein phong xa chu ky ban ra ly 12"
        ),

        // ==================== HÓA HỌC ====================
        entry(
            id = "hoa_01",
            subject = "HOA",
            level = "Cơ bản",
            title = "Các công thức tính Mol, Nồng độ & Tỉ khối",
            summary = "Bộ công thức cốt lõi cho mọi bài tập tính toán Hóa học.",
            formula = "n = m / M = N / (6,022×10²³)\nKhí ở đkc (25°C, 1 bar): n = V / 24,79\nKhí ở đktc (0°C, 1 atm): n = V / 22,4\nNồng độ mol: C_M = n / V_dd (mol/L)\nNồng độ phần trăm: C% = (m_ct / m_dd) × 100%\nLiên hệ: C_M = (10 · D · C%) / M\nTỉ khối: d_(A/B) = M_A / M_B (M_kk ≈ 29)",
            explanation = "Theo chương trình GDPT 2018 mới, điều kiện chuẩn (đkc: 25°C, 1 bar) dùng thể tích mol V_m = 24,79 L/mol. Đề cũ (đktc) dùng 22,4 L/mol.",
            example = "Tính số mol trong 9,8 g H₂SO₄ (M = 98):\nn = 9,8 / 98 = 0,1 mol.",
            extraKeywords = "so mol nong do phan tram cm ti khoi dkc 24.79 22.4 hoa hoc"
        ),
        entry(
            id = "hoa_02",
            subject = "HOA",
            level = "Cơ bản",
            title = "Dãy hoạt động hóa học của kim loại",
            summary = "Thứ tự tính khử giảm dần và quy tắc phản ứng đẩy kim loại / axit.",
            formula = "K · Ba · Ca · Na · Mg · Al · Zn · Fe · Ni · Sn · Pb · (H) · Cu · Hg · Ag · Pt · Au",
            explanation = "Mẹo nhớ: 'Khi Bà Cần Nàng May Áo Záp Sắt Nhìn Sang Phố (Hỏi) Cửa Hàng Á Phi Âu'.\n• Trước Mg (K, Ba, Ca, Na): tác dụng mạnh với H₂O ở nhiệt độ thường.\n• Trước H: đẩy được H₂ ra khỏi dung dịch HCl, H₂SO₄ loãng.\n• Kim loại mạnh đẩy kim loại yếu ra khỏi dung dịch muối (trừ nhóm tác dụng với nước).",
            example = "Fe + CuSO₄ → FeSO₄ + Cu (Fe mạnh hơn Cu).\nCu + HCl → không phản ứng (Cu đứng sau H).",
            extraKeywords = "day hoat dong kim loai tinh khu quy tac alpha day dien hoa"
        ),
        entry(
            id = "hoa_03",
            subject = "HOA",
            level = "Nâng cao",
            title = "Cân bằng phản ứng Oxi hóa – Khử & Bảo toàn electron",
            summary = "Nguyên tắc 'Khử cho – O nhận' và phương pháp bảo toàn e giải nhanh.",
            formula = "Tổng số mol e nhường = Tổng số mol e nhận\nΣ n_khử · Δsố_oxh = Σ n_oxh · Δsố_oxh",
            explanation = "Mẹo nhớ: 'Khử cho – O nhận' (chất khử cho e → số oxi hóa tăng; chất oxi hóa nhận e → số oxi hóa giảm). Bảo toàn e giúp giải nhanh bài toán kim loại + HNO₃ / H₂SO₄ đặc không cần viết phương trình.",
            example = "Cu + 4HNO₃ (đặc) → Cu(NO₃)₂ + 2NO₂↑ + 2H₂O\n(Cu⁰ → Cu⁺² + 2e ; N⁺⁵ + 1e → N⁺⁴).",
            extraKeywords = "oxi hoa khu bao toan electron can bang phuong trinh hno3 hoa 10 12"
        ),
        entry(
            id = "hoa_04",
            subject = "HOA",
            level = "Nâng cao",
            title = "pH, Axit – Bazơ (Brønsted–Lowry) & Điện ly",
            summary = "Tính pH dung dịch mạnh, tích số ion của nước và chất chỉ thị.",
            formula = "K_w = [H⁺]·[OH⁻] = 10⁻¹⁴ (ở 25°C)\npH = -log[H⁺] ; pOH = -log[OH⁻]\npH + pOH = 14\n• pH < 7: Axit (quỳ hóa đỏ)\n• pH = 7: Trung tính\n• pH > 7: Bazơ (quỳ hóa xanh, phenolphtalein hóa hồng)",
            explanation = "Theo Brønsted–Lowry: Axit là chất cho proton (H⁺), Bazơ là chất nhận proton (H⁺).",
            example = "Dung dịch HCl 0,01 M → [H⁺] = 10⁻² M → pH = 2.\nDung dịch NaOH 0,001 M → pOH = 3 → pH = 11.",
            extraKeywords = "ph axit bazo dien ly bronsted quy tim phenolphtalein hoa 11"
        ),
        entry(
            id = "hoa_05",
            subject = "HOA",
            level = "Cơ bản",
            title = "Nguyên tử khối & Hóa trị các nguyên tố trọng tâm",
            summary = "Tra cứu nhanh M (g/mol) và hóa trị thường gặp khi không có bảng tuần hoàn.",
            formula = "H=1(I) · C=12(IV) · N=14(III) · O=16(II) · Na=23(I)\nMg=24(II) · Al=27(III) · P=31(III,V) · S=32(II,IV,VI)\nCl=35,5(I) · K=39(I) · Ca=40(II) · Fe=56(II,III)\nCu=64(II) · Zn=65(II) · Br=80(I) · Ag=108(I) · Ba=137(II)",
            explanation = "Gốc axit thông dụng: -OH (I, 17), -NO₃ (I, 62), -Cl (I, 35,5), =SO₄ (II, 96), =CO₃ (II, 60), =SO₃ (II, 80), ≡PO₄ (III, 95), -NH₄⁺ (I, 18).",
            example = "M(CaCO₃) = 40 + 12 + 16×3 = 100 g/mol.\nM(Fe₂O₃) = 56×2 + 16×3 = 160 g/mol.",
            extraKeywords = "nguyen tu khoi bang tuan hoan hoa tri phan tu khoi goc axit"
        ),
        entry(
            id = "hoa_06",
            subject = "HOA",
            level = "Nâng cao",
            title = "Hóa hữu cơ: Hiđrocacbon, Ancol, Axit & Este",
            summary = "Công thức tổng quát, phản ứng đặc trưng và este hóa / xà phòng hóa.",
            formula = "Ankan: CₙH₂ₙ₊₂ (n≥1) | Anken: CₙH₂ₙ (n≥2) | Ankin: CₙH₂ₙ₋₂ (n≥2)\nAncol no đơn chức: CₙH₂ₙ₊₁OH\nAxit cacboxylic no đơn: CₙH₂ₙ₊₁COOH\nEste no đơn: CₙH₂ₙO₂ (n≥2) ; RCOOR'\nEste hóa: RCOOH + R'OH ⇌ RCOOR' + H₂O (H₂SO₄ đ, t°)\nXà phòng hóa: RCOOR' + NaOH → RCOONa + R'OH",
            explanation = "Nhận biết nhanh: Anken/Ankin làm mất màu dd Br₂; Ank-1-in tạo kết tủa vàng với AgNO₃/NH₃; Andehit (RCHO) và Glucozơ có phản ứng tráng bạc (→ 2Ag).",
            example = "Đốt cháy hoàn toàn este no đơn chức luôn thu được n(CO₂) = n(H₂O).",
            extraKeywords = "hoa huu co ankan anken ankin ancol axit este xa phong hoa trang bac hoa 11 12"
        ),
        entry(
            id = "hoa_07",
            subject = "HOA",
            level = "Nâng cao",
            title = "Điện phân & Định luật Faraday",
            summary = "Tính khối lượng chất giải phóng ở điện cực.",
            formula = "m = (A · I · t) / (n · F)\nSố mol e trao đổi: n_e = (I · t) / F\n(F = 96.500 C/mol)",
            explanation = "A là nguyên tử khối, n là số electron trao đổi của ion, I là cường độ dòng điện (A), t là thời gian (giây).",
            example = "Điện phân CuSO₄ với I = 5 A trong 1930 s:\nn_e = (5·1930)/96500 = 0,1 mol → n_Cu = 0,05 mol → m = 3,2 g.",
            extraKeywords = "dien phan faraday anot catot 96500 hoa 12"
        ),

        // ==================== SINH HỌC ====================
        entry(
            id = "sinh_01",
            subject = "SINH",
            level = "Cơ bản",
            title = "Cấu trúc & Công thức tính ADN (DNA)",
            summary = "Nguyên tắc bổ sung, chiều dài, khối lượng và liên kết hiđrô của ADN.",
            formula = "NTBS: A = T ; G = X (C)\nN = 2A + 2G = 2(A + G)\n%A + %G = 50%\nChiều dài: L = (N / 2) × 3,4 Å (1 μm = 10⁴ Å)\nSố chu kỳ xoắn: C = N / 20\nKhối lượng: M = N × 300 đvC\nLiên kết hiđrô: H = 2A + 3G = N + G",
            explanation = "ADN gồm 2 mạch xoắn kép ngược chiều. Nhân đôi ADN theo nguyên tắc bán bảo toàn: sau k lần nhân đôi từ 1 ADN tạo ra 2ᵏ ADN con.",
            example = "Gen dài 5100 Å có A = 600:\nN = 2×5100/3,4 = 3000 nu → G = 3000/2 - 600 = 900 nu → H = 2(600)+3(900) = 3900.",
            extraKeywords = "adn dna gen nucleotit lien ket hidro nhan doi chieu dai sinh 9 12"
        ),
        entry(
            id = "sinh_02",
            subject = "SINH",
            level = "Nâng cao",
            title = "Phiên mã (ARN), Dịch mã & Mã di truyền",
            summary = "Quá trình truyền đạt thông tin ADN → mARN → Prôtêin.",
            formula = "Số rN của mARN: rN = N / 2\nSố bộ ba (codon): rN / 3\nBộ ba mở đầu: 5'AUG3' (Met)\n3 bộ ba kết thúc: 5'UAA3', 5'UAG3', 5'UGA3'\nSố axit amin chuỗi hoàn chỉnh: (rN / 3) - 2",
            explanation = "NTBS khi phiên mã: A_gốc → U, T_gốc → A, G_gốc → X, X_gốc → G. Mã di truyền có tính phổ biến, đặc hiệu và thoái hóa.",
            example = "mARN có 900 rN → có 300 bộ ba → chuỗi polipeptit hoàn chỉnh có 300 - 2 = 298 axit amin.",
            extraKeywords = "arn mrna phien ma dich ma ma di truyen codon protein axit amin sinh 12"
        ),
        entry(
            id = "sinh_03",
            subject = "SINH",
            level = "Cơ bản",
            title = "Nguyên phân & Giảm phân",
            summary = "Cơ chế phân bào tạo tế bào sinh dưỡng và giao tử.",
            formula = "Từ a tế bào (2n) nguyên phân k lần:\n• Số tế bào con: a · 2ᵏ (bộ NST 2n)\n• Số NST môi trường cung cấp: a · 2n · (2ᵏ - 1)\nGiảm phân từ 1 tế bào (2n):\n• Đực → 4 tinh trùng (n)\n• Cái → 1 trứng (n) + 3 thể cực",
            explanation = "Thứ tự 4 kỳ: Kì đầu → Kì giữa (NST co xoắn cực đại, xếp 1 hàng ở NP / 2 hàng ở GP I) → Kì sau (phân li) → Kì cuối.",
            example = "1 tế bào người (2n=46) nguyên phân 3 lần tạo 2³ = 8 tế bào con, mỗi tế bào 46 NST.",
            extraKeywords = "nguyen phan giam phan phan bao nhiem sac the nst giao tu sinh 10"
        ),
        entry(
            id = "sinh_04",
            subject = "SINH",
            level = "Nâng cao",
            title = "Quy luật Menđen & Di truyền quần thể (Hardy–Weinberg)",
            summary = "Tỉ lệ lai phân ly, phân ly độc lập và cấu trúc di truyền quần thể cân bằng.",
            formula = "Lai 1 cặp (Aa × Aa): KG 1:2:1 ; KH 3:1 (trội hoàn toàn)\nLai 2 cặp (AaBb × AaBb): KH 9:3:3:1\nCân bằng Hardy–Weinberg:\np + q = 1  ⇒  p²(AA) + 2pq(Aa) + q²(aa) = 1\nTần số alen: p(A) = d + h/2 ; q(a) = r + h/2",
            explanation = "Tự thụ phấn qua n thế hệ: tỉ lệ dị hợp Aa giảm dần (1/2)ⁿ, tỉ lệ đồng hợp AA và aa tăng đều.",
            example = "Quần thể cân bằng có 4% aa (q² = 0,04) → q = 0,2 → p = 0,8 → Aa = 2·0,8·0,2 = 32%.",
            extraKeywords = "menden lai phan ly doc lap quan the hardy weinberg alen di truyen sinh 12"
        ),
        entry(
            id = "sinh_05",
            subject = "SINH",
            level = "Cơ bản",
            title = "Quang hợp & Hô hấp tế bào",
            summary = "Phương trình tổng quát chuyển hóa năng lượng ở thực vật và sinh vật.",
            formula = "Quang hợp (Lục lạp):\n6CO₂ + 12H₂O → C₆H₁₂O₆ + 6O₂ + 6H₂O (Ánh sáng, diệp lục)\nHô hấp hiếu khí (Ti thể):\nC₆H₁₂O₆ + 6O₂ → 6CO₂ + 6H₂O + ~30–32 ATP",
            explanation = "Quang hợp gồm pha sáng (ở tilacoit, tạo ATP, NADPH, O₂) và pha tối/chu trình Calvin (ở chất nền stroma, cố định CO₂ tạo đường).",
            example = "Thực vật C4 (ngô, mía) có năng suất quang hợp cao hơn C3 (lúa, đậu) vì không có hô hấp sáng.",
            extraKeywords = "quang hop ho hap te bao luc lap ti the atp calvin sinh 10 11"
        ),
        entry(
            id = "sinh_06",
            subject = "SINH",
            level = "Cơ bản",
            title = "Hệ tuần hoàn, Nhóm máu ABO & Sơ đồ truyền máu",
            summary = "Nguyên tắc truyền máu an toàn theo kháng nguyên và kháng thể.",
            formula = "O (chuyên cho) → A, B, AB\nA → A, AB  |  B → B, AB\nAB → AB (chuyên nhận)",
            explanation = "Hồng cầu nhóm A có kháng nguyên A, huyết tương có kháng thể β. Không để kháng nguyên và kháng thể tương ứng gặp nhau gây kết dính hồng cầu. Trong thực tế y khoa luôn ưu tiên truyền máu cùng nhóm.",
            example = "Người nhóm máu A có thể nhận máu nhóm A và nhóm O (lượng nhỏ khi khẩn cấp).",
            extraKeywords = "nhom mau abo truyen mau tuan hoan tim mach sinh 8 11"
        ),

        // ==================== MẸO VẶT CUỘC SỐNG ====================
        entry(
            id = "meo_01",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Kỹ thuật học tập Pomodoro & Active Recall",
            summary = "Phương pháp tự học tập trung sâu, ghi nhớ gấp đôi không bị kiệt sức.",
            formula = "Pomodoro: 25 phút tập trung → 5 phút nghỉ ngắn\nSau 4 chu kỳ → nghỉ dài 15–30 phút\nSpaced Repetition: Ôn lại sau 1 ngày · 3 ngày · 7 ngày · 21 ngày",
            explanation = "Kết hợp Active Recall (gấp sách lại tự giảng hoặc làm câu hỏi thay vì chỉ đọc lướt/highlight) và kỹ thuật Feynman (giải thích khái niệm khó bằng ngôn ngữ đơn giản như cho học sinh lớp 5).",
            example = "Khi ôn công thức Vật lý, viết tên định luật ra giấy rồi tự nhớ lại công thức và đơn vị trước khi mở vở kiểm tra.",
            extraKeywords = "meo hoc tap pomodoro ghi nho active recall feynman on thi tap trung"
        ),
        entry(
            id = "meo_02",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Sơ cứu nhanh: Bỏng nhẹ, Chảy máu cam & Hóc dị vật",
            summary = "Xử trí đúng cách các tình huống thường gặp hằng ngày.",
            formula = "Bỏng nhẹ: Xả nước mát (15–20°C) liên tục 15–20 phút\nChảy máu cam: Cúi nhẹ đầu về trước, bóp cánh mũi 10 phút",
            explanation = "• Bỏng nhẹ: TUYỆT ĐỐI KHÔNG bôi kem đánh răng, nước mắm hay chườm đá trực tiếp vì gây tổn thương mô sâu hơn.\n• Chảy máu cam: Không ngửa đầu ra sau để tránh máu chảy xuống cổ họng gây sặc/nôn.\n• Hóc dị vật nặng (không nói/ho được): Gọi cấp cứu 115 và thực hiện ép bụng Heimlich.",
            example = "Bị bỏng nước sôi ở tay: đưa ngay dưới vòi nước sạch mát đang chảy nhẹ 15 phút, sau đó che bằng gạc sạch không dính.",
            extraKeywords = "so cuu bong nhe chay mau cam hoc di vat y te suc khoe doi song 115"
        ),
        entry(
            id = "meo_03",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Mẹo nhà bếp: Khử mùi, Giữ rau tươi & Tẩy cặn ấm đun",
            summary = "Dùng nguyên liệu tự nhiên (giấm, chanh, baking soda) an toàn, tiết kiệm.",
            formula = "Tẩy cặn ấm siêu tốc: Nước + 2 thìa giấm trắng (hoặc 1 quả chanh)\nĐun sôi → ngâm 20 phút → rửa sạch",
            explanation = "• Khử mùi tủ lạnh: Đặt 1 chén nhỏ baking soda hoặc bã cà phê khô vào góc tủ.\n• Giữ rau xanh tươi lâu: Rửa ráo hẳn nước, lót khăn giấy hút ẩm trong hộp kín.\n• Thái hành không cay mắt: Ướp lạnh củ hành 15 phút trước khi cắt hoặc dùng dao thật bén.",
            example = "Cặn trắng trong ấm đun là CaCO₃/MgCO₃; axit axetic trong giấm (CH₃COOH) hòa tan chúng thành muối tan dễ rửa sạch.",
            extraKeywords = "nha bep khu mui tu lanh tay can am sieu toc giam baking soda giu rau tuoi"
        ),
        entry(
            id = "meo_04",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Mẹo tẩy vết mực, dầu mỡ & ố vàng trên áo trắng",
            summary = "Cứu áo đồng phục học sinh nhanh gọn ngay tại nhà.",
            formula = "Vết mực bút bi → Cồn 70° hoặc nước rửa tay khô\nVết dầu mỡ → Nước rửa chén thoa trực tiếp trước khi giặt\nVết ố mồ hôi → Baking soda + nước cốt chanh",
            explanation = "Luôn xử lý vết bẩn càng sớm càng tốt. Với vết mực, lót khăn giấy bên dưới lớp vải rồi thấm cồn chấm nhẹ (không chà mạnh làm loang). Với vết máu, chỉ giặt bằng NƯỚC LẠNH (nước nóng làm đông protein khó tẩy).",
            example = "Áo trắng dính mực bi: thấm cồn 70° lên bông gòn, dặm nhiều lần cho đến khi mực tan sang khăn giấy lót dưới, rồi giặt xà phòng.",
            extraKeywords = "tay vet muc ao trang dong phuc dau mo o vang giat quan ao"
        ),
        entry(
            id = "meo_05",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Tiết kiệm pin điện thoại & Xử lý khi máy dính nước",
            summary = "Bảo vệ thiết bị điện tử bền bỉ và an toàn.",
            formula = "Duy trì pin lý tưởng: 20% – 80%\nMáy rơi nước: TẮT NGUỒN NGAY · KHÔNG SẠC · KHÔNG SẤY NÓNG",
            explanation = "• Khi mất mạng, bật Chế độ máy bay để máy không tốn pin dò sóng liên tục (vẫn dùng được Gia Sư AI ngoại tuyến).\n• Máy dính nước: Lau khô bên ngoài, đặt nơi thoáng gió hoặc túi có gói hút ẩm silica gel ít nhất 24–48 giờ trước khi bật lại (tránh dùng gạo vì bụi tinh bột dễ lọt vào cổng sạc).",
            example = "Giảm độ sáng màn hình, bật giao diện Tối trên màn hình OLED và tắt GPS/Bluetooth khi không dùng giúp tăng 30–40% thời lượng pin.",
            extraKeywords = "tiet kiem pin dien thoai roi nuoc vao nuoc cong nghe meo vat"
        ),
        entry(
            id = "meo_06",
            subject = "MEO_VAT",
            level = "Đời sống",
            title = "Ngủ ngon & Giảm căng thẳng trước kỳ thi",
            summary = "Bài tập thở 4-7-8 và vệ sinh giấc ngủ giúp đầu óc minh mẫn.",
            formula = "Thở 4-7-8: Hít vào mũi 4 giây → Giữ hơi 7 giây → Thở ra miệng 8 giây\nLặp lại 4 chu kỳ",
            explanation = "• Ngủ đủ 7–8 tiếng giúp não bộ chuyển kiến thức từ trí nhớ ngắn hạn sang dài hạn (thức trắng học nhồi làm giảm khả năng suy luận).\n• Ngừng nhìn màn hình sáng 30–45 phút trước khi ngủ và tránh cà phê/trà đậm sau 15h.",
            example = "Khi hồi hộp trong phòng thi, hít thở 4-7-8 khoảng 1 phút sẽ làm chậm nhịp tim và giúp bình tĩnh đọc đề chính xác hơn.",
            extraKeywords = "ngu ngon cang thang stress truoc ky thi tho 4 7 8 suc khoe tam ly"
        ),
    ) + KnowledgeSeedExtras.buildExtraEntries() + KnowledgeSeedLiterature.buildEntries()
}
