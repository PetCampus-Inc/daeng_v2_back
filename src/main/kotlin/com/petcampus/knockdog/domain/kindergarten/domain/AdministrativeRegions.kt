package com.petcampus.knockdog.domain.kindergarten.domain

data class SidoRegion(
    val code: String,
    val shortName: String,
    val fullName: String,
    val centerLat: Double,
    val centerLng: Double,
)

object AdministrativeRegions {
    const val UNKNOWN_SIDO_CODE = "00"
    const val UNKNOWN_SIGUNGU_CODE = "00000"

    private val SIDO_LIST =
        listOf(
            SidoRegion("11", "서울", "서울특별시", 37.5665, 126.9780),
            SidoRegion("26", "부산", "부산광역시", 35.1796, 129.0756),
            SidoRegion("27", "대구", "대구광역시", 35.8714, 128.6014),
            SidoRegion("28", "인천", "인천광역시", 37.4563, 126.7052),
            SidoRegion("29", "광주", "광주광역시", 35.1595, 126.8526),
            SidoRegion("30", "대전", "대전광역시", 36.3504, 127.3845),
            SidoRegion("31", "울산", "울산광역시", 35.5384, 129.3114),
            SidoRegion("36", "세종", "세종특별자치시", 36.4800, 127.2890),
            SidoRegion("41", "경기", "경기도", 37.4138, 127.5183),
            SidoRegion("42", "강원", "강원도", 37.8228, 128.1555),
            SidoRegion("43", "충북", "충청북도", 36.8, 127.7),
            SidoRegion("44", "충남", "충청남도", 36.5184, 126.8),
            SidoRegion("45", "전북", "전라북도", 35.7175, 127.153),
            SidoRegion("46", "전남", "전라남도", 34.8679, 126.991),
            SidoRegion("47", "경북", "경상북도", 36.4919, 128.888),
            SidoRegion("48", "경남", "경상남도", 35.4606, 128.2132),
            SidoRegion("50", "제주", "제주특별자치도", 33.4996, 126.5312),
        )

    private val SIDO_BY_CODE = SIDO_LIST.associateBy { it.code }

    private val SIGUNGU_CODE_BY_NAME =
        mapOf(
            "서울특별시 종로구" to "11110",
            "서울특별시 중구" to "11140",
            "서울특별시 용산구" to "11170",
            "서울특별시 성동구" to "11200",
            "서울특별시 광진구" to "11215",
            "서울특별시 동대문구" to "11230",
            "서울특별시 중랑구" to "11260",
            "서울특별시 성북구" to "11290",
            "서울특별시 강북구" to "11305",
            "서울특별시 도봉구" to "11320",
            "서울특별시 노원구" to "11350",
            "서울특별시 은평구" to "11380",
            "서울특별시 서대문구" to "11410",
            "서울특별시 마포구" to "11440",
            "서울특별시 양천구" to "11470",
            "서울특별시 강서구" to "11500",
            "서울특별시 구로구" to "11530",
            "서울특별시 금천구" to "11545",
            "서울특별시 영등포구" to "11560",
            "서울특별시 동작구" to "11590",
            "서울특별시 관악구" to "11620",
            "서울특별시 서초구" to "11650",
            "서울특별시 강남구" to "11680",
            "서울특별시 송파구" to "11710",
            "서울특별시 강동구" to "11740",
            "부산광역시 중구" to "26110",
            "부산광역시 서구" to "26140",
            "부산광역시 동구" to "26170",
            "부산광역시 영도구" to "26200",
            "부산광역시 부산진구" to "26230",
            "부산광역시 동래구" to "26260",
            "부산광역시 남구" to "26290",
            "부산광역시 북구" to "26320",
            "부산광역시 해운대구" to "26350",
            "부산광역시 사하구" to "26380",
            "부산광역시 금정구" to "26410",
            "부산광역시 강서구" to "26440",
            "부산광역시 연제구" to "26470",
            "부산광역시 수영구" to "26500",
            "부산광역시 사상구" to "26530",
            "부산광역시 기장군" to "26710",
            "대구광역시 중구" to "27110",
            "대구광역시 동구" to "27140",
            "대구광역시 서구" to "27170",
            "대구광역시 남구" to "27200",
            "대구광역시 북구" to "27230",
            "대구광역시 수성구" to "27260",
            "대구광역시 달서구" to "27290",
            "대구광역시 달성군" to "27710",
            "인천광역시 중구" to "28110",
            "인천광역시 동구" to "28140",
            "인천광역시 미추홀구" to "28177",
            "인천광역시 연수구" to "28185",
            "인천광역시 남동구" to "28200",
            "인천광역시 부평구" to "28237",
            "인천광역시 계양구" to "28245",
            "인천광역시 서구" to "28260",
            "인천광역시 강화군" to "28710",
            "인천광역시 옹진군" to "28720",
            "광주광역시 동구" to "29110",
            "광주광역시 서구" to "29140",
            "광주광역시 남구" to "29155",
            "광주광역시 북구" to "29170",
            "광주광역시 광산구" to "29200",
            "대전광역시 동구" to "30110",
            "대전광역시 중구" to "30140",
            "대전광역시 서구" to "30170",
            "대전광역시 유성구" to "30200",
            "대전광역시 대덕구" to "30230",
            "울산광역시 중구" to "31110",
            "울산광역시 남구" to "31140",
            "울산광역시 동구" to "31170",
            "울산광역시 북구" to "31200",
            "울산광역시 울주군" to "31710",
            "세종특별자치시" to "36110",
            "경기도 수원시 장안구" to "41111",
            "경기도 수원시 권선구" to "41113",
            "경기도 수원시 팔달구" to "41115",
            "경기도 수원시 영통구" to "41117",
            "경기도 성남시 수정구" to "41131",
            "경기도 성남시 중원구" to "41133",
            "경기도 성남시 분당구" to "41135",
            "경기도 의정부시" to "41150",
            "경기도 안양시 만안구" to "41171",
            "경기도 안양시 동안구" to "41173",
            "경기도 부천시" to "41190",
            "경기도 광명시" to "41210",
            "경기도 평택시" to "41220",
            "경기도 동두천시" to "41250",
            "경기도 안산시 상록구" to "41271",
            "경기도 안산시 단원구" to "41273",
            "경기도 고양시 덕양구" to "41281",
            "경기도 고양시 일산동구" to "41285",
            "경기도 고양시 일산서구" to "41287",
            "경기도 과천시" to "41290",
            "경기도 구리시" to "41310",
            "경기도 남양주시" to "41360",
            "경기도 오산시" to "41370",
            "경기도 시흥시" to "41390",
            "경기도 군포시" to "41410",
            "경기도 의왕시" to "41430",
            "경기도 하남시" to "41450",
            "경기도 용인시 처인구" to "41461",
            "경기도 용인시 기흥구" to "41463",
            "경기도 용인시 수지구" to "41465",
            "경기도 파주시" to "41480",
            "경기도 이천시" to "41500",
            "경기도 안성시" to "41550",
            "경기도 김포시" to "41570",
            "경기도 화성시" to "41590",
            "경기도 광주시" to "41610",
            "경기도 양주시" to "41630",
            "경기도 포천시" to "41650",
            "경기도 여주시" to "41670",
            "경기도 연천군" to "41800",
            "경기도 가평군" to "41820",
            "경기도 양평군" to "41830",
        )

    private val SIGUNGU_NAME_BY_CODE =
        SIGUNGU_CODE_BY_NAME.entries.associate { (name, code) -> code to name.substringAfter(" ") }

    fun sido(code: String): SidoRegion? = SIDO_BY_CODE[code]

    fun sidoCode(address: String): String {
        val first = address.trim().substringBefore(" ")
        return SIDO_LIST.firstOrNull { first.startsWith(it.shortName) }?.code ?: UNKNOWN_SIDO_CODE
    }

    fun sigunguCode(address: String): String {
        val parts = address.trim().split(" ")
        if (parts.size < 2) return UNKNOWN_SIGUNGU_CODE
        return SIGUNGU_CODE_BY_NAME["${parts[0]} ${parts[1]}"]
            ?: parts.getOrNull(2)?.let { SIGUNGU_CODE_BY_NAME["${parts[0]} ${parts[1]} $it"] }
            ?: UNKNOWN_SIGUNGU_CODE
    }

    fun sigunguName(code: String): String? = SIGUNGU_NAME_BY_CODE[code]
}
