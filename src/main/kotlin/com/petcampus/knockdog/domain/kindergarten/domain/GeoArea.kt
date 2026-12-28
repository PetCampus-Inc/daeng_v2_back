package com.petcampus.knockdog.domain.kindergarten.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(
    val lat: Double,
    val lng: Double,
) {
    fun distanceKmTo(other: GeoPoint): Double {
        val latHalf = Math.toRadians(other.lat - lat) / 2
        val lngHalf = Math.toRadians(other.lng - lng) / 2
        val haversine = sin(latHalf).pow(2) + cos(Math.toRadians(lat)) * cos(Math.toRadians(other.lat)) * sin(lngHalf).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(haversine.coerceIn(0.0, 1.0)))
    }

    companion object {
        const val EARTH_RADIUS_KM = 6371.0
    }
}

data class GeoArea(
    val swLat: Double,
    val swLng: Double,
    val neLat: Double,
    val neLng: Double,
) {
    companion object {
        fun around(
            center: GeoPoint,
            radiusKm: Double,
        ): GeoArea {
            val latDelta = Math.toDegrees(radiusKm / GeoPoint.EARTH_RADIUS_KM)
            val lngDelta = Math.toDegrees(radiusKm / (GeoPoint.EARTH_RADIUS_KM * cos(Math.toRadians(center.lat))))
            return GeoArea(center.lat - latDelta, center.lng - lngDelta, center.lat + latDelta, center.lng + lngDelta)
        }
    }
}
