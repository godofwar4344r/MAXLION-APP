package com.shreemadhav.maxxlion.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Self-contained Material-style icons replacing the ~15 MB material-icons-extended dependency
 * so debug APKs stay small (~5 MB) and install in seconds on field phones.
 */
object MaxxlionIcons {

    val CheckCircle: ImageVector by lazy {
        icon("CheckCircle") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveTo(6.48f, 22f, 12f, 22f)
                reflectiveCurveTo(22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
                moveTo(10f, 17f); lineTo(5f, 12f); lineTo(6.41f, 10.59f)
                lineTo(10f, 14.17f); lineTo(17.59f, 6.58f); lineTo(19f, 8f); close()
            }
        }
    }

    val PlayArrow: ImageVector by lazy {
        icon("PlayArrow") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(8f, 5f); lineTo(8f, 19f); lineTo(19f, 12f); close()
            }
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.65f, 6.35f)
                curveTo(16.2f, 4.9f, 14.21f, 4f, 12f, 4f)
                curveTo(7.58f, 4f, 4.01f, 7.58f, 4.01f, 12f)
                reflectiveCurveTo(7.58f, 20f, 12f, 20f)
                curveTo(15.73f, 20f, 18.84f, 17.45f, 19.73f, 14f)
                lineTo(17.65f, 14f)
                curveTo(16.83f, 16.33f, 14.61f, 18f, 12f, 18f)
                curveTo(8.69f, 18f, 6f, 15.31f, 6f, 12f)
                reflectiveCurveTo(8.69f, 6f, 12f, 6f)
                curveTo(13.66f, 6f, 15.14f, 6.69f, 16.22f, 7.78f)
                lineTo(13f, 11f); lineTo(20f, 11f); lineTo(20f, 4f); close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.14f, 12.94f); curveTo(19.18f, 12.64f, 19.2f, 12.33f, 19.2f, 12f)
                reflectiveCurveTo(19.18f, 11.36f, 19.14f, 11.06f)
                lineTo(21.16f, 9.48f); curveTo(21.34f, 9.34f, 21.39f, 9.07f, 21.28f, 8.87f)
                lineTo(19.36f, 5.55f); curveTo(19.24f, 5.34f, 18.99f, 5.26f, 18.77f, 5.34f)
                lineTo(16.39f, 6.3f); curveTo(15.89f, 5.92f, 15.35f, 5.6f, 14.76f, 5.36f)
                lineTo(14.4f, 2.81f); curveTo(14.36f, 2.57f, 14.16f, 2.4f, 13.92f, 2.4f)
                lineTo(10.08f, 2.4f); curveTo(9.84f, 2.4f, 9.64f, 2.57f, 9.6f, 2.81f)
                lineTo(9.24f, 5.36f); curveTo(8.65f, 5.6f, 8.11f, 5.92f, 7.61f, 6.3f)
                lineTo(5.23f, 5.34f); curveTo(5.01f, 5.26f, 4.76f, 5.34f, 4.64f, 5.55f)
                lineTo(2.72f, 8.87f); curveTo(2.61f, 9.07f, 2.66f, 9.34f, 2.84f, 9.48f)
                lineTo(4.86f, 11.06f); curveTo(4.82f, 11.36f, 4.8f, 11.69f, 4.8f, 12f)
                reflectiveCurveTo(4.82f, 12.64f, 4.86f, 12.94f)
                lineTo(2.84f, 14.52f); curveTo(2.66f, 14.66f, 2.61f, 14.93f, 2.72f, 15.13f)
                lineTo(4.64f, 18.45f); curveTo(4.76f, 18.66f, 5.01f, 18.74f, 5.23f, 18.66f)
                lineTo(7.61f, 17.7f); curveTo(8.11f, 18.08f, 8.65f, 18.4f, 9.24f, 18.64f)
                lineTo(9.6f, 21.19f); curveTo(9.64f, 21.43f, 9.84f, 21.6f, 10.08f, 21.6f)
                lineTo(13.92f, 21.6f); curveTo(14.16f, 21.6f, 14.36f, 21.43f, 14.4f, 21.19f)
                lineTo(14.76f, 18.64f); curveTo(15.35f, 18.4f, 15.89f, 18.08f, 16.39f, 17.7f)
                lineTo(18.77f, 18.66f); curveTo(18.99f, 18.74f, 19.24f, 18.66f, 19.36f, 18.45f)
                lineTo(21.28f, 15.13f); curveTo(21.39f, 14.93f, 21.34f, 14.66f, 21.16f, 14.52f)
                close()
                moveTo(12f, 15.6f); curveTo(10.01f, 15.6f, 8.4f, 13.99f, 8.4f, 12f)
                reflectiveCurveTo(10.01f, 8.4f, 12f, 8.4f)
                reflectiveCurveTo(15.6f, 10.01f, 15.6f, 12f)
                reflectiveCurveTo(13.99f, 15.6f, 12f, 15.6f); close()
            }
        }
    }

    val Warning: ImageVector by lazy {
        icon("Warning") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(1f, 21f); lineTo(23f, 21f); lineTo(12f, 2f); close()
                moveTo(13f, 18f); lineTo(11f, 18f); lineTo(11f, 16f); lineTo(13f, 16f); close()
                moveTo(13f, 14f); lineTo(11f, 14f); lineTo(11f, 10f); lineTo(13f, 10f); close()
            }
        }
    }

    val Info: ImageVector by lazy {
        icon("Info") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(6.48f, 2f, 2f, 6.48f, 2f, 12f)
                reflectiveCurveTo(6.48f, 22f, 12f, 22f)
                reflectiveCurveTo(22f, 17.52f, 22f, 12f)
                reflectiveCurveTo(17.52f, 2f, 12f, 2f); close()
                moveTo(13f, 17f); lineTo(11f, 17f); lineTo(11f, 11f); lineTo(13f, 11f); close()
                moveTo(13f, 9f); lineTo(11f, 9f); lineTo(11f, 7f); lineTo(13f, 7f); close()
            }
        }
    }

    val Bolt: ImageVector by lazy {
        icon("Bolt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11f, 21f); lineTo(10f, 21f); lineTo(11f, 14f); lineTo(7.5f, 14f)
                curveTo(6.9f, 14f, 6.6f, 13.3f, 7f, 12.8f)
                lineTo(13f, 3f); lineTo(14f, 3f); lineTo(13f, 10f); lineTo(16.5f, 10f)
                curveTo(17.1f, 10f, 17.4f, 10.7f, 17f, 11.2f)
                lineTo(11f, 21f); close()
            }
        }
    }

    val Battery: ImageVector by lazy {
        icon("Battery") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15.67f, 4f); lineTo(14f, 4f); lineTo(14f, 2f); lineTo(10f, 2f); lineTo(10f, 4f)
                lineTo(8.33f, 4f); curveTo(7.6f, 4f, 7f, 4.6f, 7f, 5.33f); lineTo(7f, 20.67f)
                curveTo(7f, 21.4f, 7.6f, 22f, 8.33f, 22f); lineTo(15.67f, 22f)
                curveTo(16.4f, 22f, 17f, 21.4f, 17f, 20.67f); lineTo(17f, 5.33f)
                curveTo(17f, 4.6f, 16.4f, 4f, 15.67f, 4f); close()
            }
        }
    }

    val Solar: ImageVector by lazy {
        icon("Solar") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 7f); curveTo(9.24f, 7f, 7f, 9.24f, 7f, 12f)
                reflectiveCurveTo(9.24f, 17f, 12f, 17f)
                reflectiveCurveTo(17f, 14.76f, 17f, 12f)
                reflectiveCurveTo(14.76f, 7f, 12f, 7f); close()
                moveTo(11f, 1f); lineTo(13f, 1f); lineTo(13f, 4f); lineTo(11f, 4f); close()
                moveTo(11f, 20f); lineTo(13f, 20f); lineTo(13f, 23f); lineTo(11f, 23f); close()
                moveTo(1f, 11f); lineTo(4f, 11f); lineTo(4f, 13f); lineTo(1f, 13f); close()
                moveTo(20f, 11f); lineTo(23f, 11f); lineTo(23f, 13f); lineTo(20f, 13f); close()
            }
        }
    }

    val Wifi: ImageVector by lazy {
        icon("Wifi") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(1f, 9f); lineTo(3f, 11f)
                curveTo(7.97f, 6.03f, 16.03f, 6.03f, 21f, 11f); lineTo(23f, 9f)
                curveTo(16.93f, 2.93f, 7.08f, 2.93f, 1f, 9f); close()
                moveTo(9f, 17f); lineTo(12f, 20f); lineTo(15f, 17f)
                curveTo(13.35f, 15.34f, 10.66f, 15.34f, 9f, 17f); close()
                moveTo(5f, 13f); lineTo(7f, 15f)
                curveTo(9.76f, 12.24f, 14.24f, 12.24f, 17f, 15f); lineTo(19f, 13f)
                curveTo(15.14f, 9.14f, 8.87f, 9.14f, 5f, 13f); close()
            }
        }
    }

    val WifiOff: ImageVector by lazy {
        icon("WifiOff") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22.99f, 9f); lineTo(21f, 11f)
                curveTo(18.75f, 8.75f, 15.83f, 7.42f, 12.8f, 7.16f)
                lineTo(10.6f, 4.96f); curveTo(15.16f, 4.43f, 19.72f, 5.73f, 22.99f, 9f); close()
                moveTo(3.28f, 3f); lineTo(2f, 4.27f); lineTo(4.05f, 6.32f)
                curveTo(2.94f, 7.07f, 1.92f, 7.97f, 1f, 9f); lineTo(3f, 11f)
                curveTo(4.15f, 9.85f, 5.49f, 8.98f, 6.94f, 8.4f)
                lineTo(9.81f, 11.27f); curveTo(8.11f, 11.7f, 6.53f, 12.56f, 5.22f, 13.78f)
                lineTo(7.22f, 15.78f); curveTo(8.56f, 14.44f, 10.29f, 13.73f, 12.06f, 13.69f)
                lineTo(14.12f, 15.75f); curveTo(12.25f, 15.44f, 10.31f, 16.01f, 9f, 17.32f)
                lineTo(12f, 20.32f); lineTo(15f, 17.32f)
                lineTo(19.73f, 22f); lineTo(21f, 20.73f); lineTo(3.28f, 3f); close()
            }
        }
    }

    val Bluetooth: ImageVector by lazy {
        icon("Bluetooth") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(17.71f, 7.71f); lineTo(12f, 2f); lineTo(11f, 2f); lineTo(11f, 9.59f)
                lineTo(6.41f, 5f); lineTo(5f, 6.41f); lineTo(10.59f, 12f)
                lineTo(5f, 17.59f); lineTo(6.41f, 19f); lineTo(11f, 14.41f)
                lineTo(11f, 22f); lineTo(12f, 22f); lineTo(17.71f, 16.29f)
                lineTo(13.41f, 12f); lineTo(17.71f, 7.71f); close()
                moveTo(13f, 5.83f); lineTo(14.88f, 7.71f); lineTo(13f, 9.59f); close()
                moveTo(14.88f, 16.29f); lineTo(13f, 18.17f); lineTo(13f, 14.41f); close()
            }
        }
    }

    val Cloud: ImageVector by lazy {
        icon("Cloud") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(19.35f, 10.04f)
                curveTo(18.67f, 6.59f, 15.64f, 4f, 12f, 4f)
                curveTo(9.11f, 4f, 6.6f, 5.64f, 5.35f, 8.04f)
                curveTo(2.34f, 8.36f, 0f, 10.91f, 0f, 14f)
                curveTo(0f, 17.31f, 2.69f, 20f, 6f, 20f)
                lineTo(19f, 20f)
                curveTo(21.76f, 20f, 24f, 17.76f, 24f, 15f)
                curveTo(24f, 12.36f, 21.95f, 10.22f, 19.35f, 10.04f); close()
            }
        }
    }

    val Code: ImageVector by lazy {
        icon("Code") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9.4f, 16.6f); lineTo(4.8f, 12f); lineTo(9.4f, 7.4f); lineTo(8f, 6f)
                lineTo(2f, 12f); lineTo(8f, 18f); close()
                moveTo(14.6f, 16.6f); lineTo(19.2f, 12f); lineTo(14.6f, 7.4f); lineTo(16f, 6f)
                lineTo(22f, 12f); lineTo(16f, 18f); close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f); lineTo(10f, 19f); lineTo(10f, 5f); lineTo(6f, 5f); close()
                moveTo(14f, 5f); lineTo(14f, 19f); lineTo(18f, 19f); lineTo(18f, 5f); close()
            }
        }
    }

    val Copy: ImageVector by lazy {
        icon("Copy") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 1f); lineTo(4f, 1f); curveTo(2.9f, 1f, 2f, 1.9f, 2f, 3f)
                lineTo(2f, 17f); lineTo(4f, 17f); lineTo(4f, 3f); lineTo(16f, 3f); close()
                moveTo(19f, 5f); lineTo(8f, 5f); curveTo(6.9f, 5f, 6f, 5.9f, 6f, 7f)
                lineTo(6f, 21f); curveTo(6f, 22.1f, 6.9f, 23f, 8f, 23f)
                lineTo(19f, 23f); curveTo(20.1f, 23f, 21f, 22.1f, 21f, 21f)
                lineTo(21f, 7f); curveTo(21f, 5.9f, 20.1f, 5f, 19f, 5f); close()
                moveTo(19f, 21f); lineTo(8f, 21f); lineTo(8f, 7f); lineTo(19f, 7f); close()
            }
        }
    }

    val Thermostat: ImageVector by lazy {
        icon("Thermostat") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(15f, 13f); lineTo(15f, 5f)
                curveTo(15f, 3.34f, 13.66f, 2f, 12f, 2f)
                reflectiveCurveTo(9f, 3.34f, 9f, 5f); lineTo(9f, 13f)
                curveTo(7.79f, 13.91f, 7f, 15.37f, 7f, 17f)
                curveTo(7f, 19.76f, 9.24f, 22f, 12f, 22f)
                reflectiveCurveTo(17f, 19.76f, 17f, 17f)
                curveTo(17f, 15.37f, 16.21f, 13.91f, 15f, 13f); close()
            }
        }
    }

    val Delete: ImageVector by lazy {
        icon("Delete") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 19f); curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                lineTo(16f, 21f); curveTo(17.1f, 21f, 18f, 20.1f, 18f, 19f)
                lineTo(18f, 7f); lineTo(6f, 7f); close()
                moveTo(19f, 4f); lineTo(15.5f, 4f); lineTo(14.5f, 3f); lineTo(9.5f, 3f)
                lineTo(8.5f, 4f); lineTo(5f, 4f); lineTo(5f, 6f); lineTo(19f, 6f); close()
            }
        }
    }

    val Person: ImageVector by lazy {
        icon("Person") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 12f); curveTo(14.21f, 12f, 16f, 10.21f, 16f, 8f)
                reflectiveCurveTo(14.21f, 4f, 12f, 4f)
                reflectiveCurveTo(8f, 5.79f, 8f, 8f)
                reflectiveCurveTo(9.79f, 12f, 12f, 12f); close()
                moveTo(12f, 14f); curveTo(9.33f, 14f, 4f, 15.34f, 4f, 18f)
                lineTo(4f, 20f); lineTo(20f, 20f); lineTo(20f, 18f)
                curveTo(20f, 15.34f, 14.67f, 14f, 12f, 14f); close()
            }
        }
    }

    val Home: ImageVector by lazy {
        icon("Home") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f); lineTo(21f, 10.8f); lineTo(21f, 20f)
                curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                lineTo(14.5f, 21f); lineTo(14.5f, 14.5f); lineTo(9.5f, 14.5f)
                lineTo(9.5f, 21f); lineTo(4f, 21f)
                curveTo(3.45f, 21f, 3f, 20.55f, 3f, 20f)
                lineTo(3f, 10.8f); close()
            }
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 11f); lineTo(7.83f, 11f); lineTo(13.42f, 5.41f)
                lineTo(12f, 4f); lineTo(4f, 12f); lineTo(12f, 20f)
                lineTo(13.41f, 18.59f); lineTo(7.83f, 13f); lineTo(20f, 13f); close()
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        icon("ArrowRight") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 11f); lineTo(16.17f, 11f); lineTo(10.58f, 5.41f)
                lineTo(12f, 4f); lineTo(20f, 12f); lineTo(12f, 20f)
                lineTo(10.59f, 18.59f); lineTo(16.17f, 13f); lineTo(4f, 13f); close()
            }
        }
    }

    val Lock: ImageVector by lazy {
        icon("Lock") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(18f, 9f); lineTo(17f, 9f); lineTo(17f, 7f)
                curveTo(17f, 4.24f, 14.76f, 2f, 12f, 2f)
                reflectiveCurveTo(7f, 4.24f, 7f, 7f); lineTo(7f, 9f); lineTo(6f, 9f)
                curveTo(4.9f, 9f, 4f, 9.9f, 4f, 11f); lineTo(4f, 20f)
                curveTo(4f, 21.1f, 4.9f, 22f, 6f, 22f); lineTo(18f, 22f)
                curveTo(19.1f, 22f, 20f, 21.1f, 20f, 20f); lineTo(20f, 11f)
                curveTo(20f, 9.9f, 19.1f, 9f, 18f, 9f); close()
                moveTo(9f, 7f); curveTo(9f, 5.34f, 10.34f, 4f, 12f, 4f)
                reflectiveCurveTo(15f, 5.34f, 15f, 7f); lineTo(15f, 9f); lineTo(9f, 9f); close()
                moveTo(12f, 17f); curveTo(10.9f, 17f, 10f, 16.1f, 10f, 15f)
                reflectiveCurveTo(10.9f, 13f, 12f, 13f)
                reflectiveCurveTo(14f, 13.9f, 14f, 15f)
                reflectiveCurveTo(13.1f, 17f, 12f, 17f); close()
            }
        }
    }

    val Eye: ImageVector by lazy {
        icon("Eye") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 4.5f); curveTo(7f, 4.5f, 2.73f, 7.61f, 1f, 12f)
                curveTo(2.73f, 16.39f, 7f, 19.5f, 12f, 19.5f)
                reflectiveCurveTo(21.27f, 16.39f, 23f, 12f)
                curveTo(21.27f, 7.61f, 17f, 4.5f, 12f, 4.5f); close()
                moveTo(12f, 17f); curveTo(9.24f, 17f, 7f, 14.76f, 7f, 12f)
                reflectiveCurveTo(9.24f, 7f, 12f, 7f)
                reflectiveCurveTo(17f, 9.24f, 17f, 12f)
                reflectiveCurveTo(14.76f, 17f, 12f, 17f); close()
                moveTo(12f, 9f); curveTo(10.34f, 9f, 9f, 10.34f, 9f, 12f)
                reflectiveCurveTo(10.34f, 15f, 12f, 15f)
                reflectiveCurveTo(15f, 13.66f, 15f, 12f)
                reflectiveCurveTo(13.66f, 9f, 12f, 9f); close()
            }
        }
    }

    val Mail: ImageVector by lazy {
        icon("Mail") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(20f, 4f); lineTo(4f, 4f); curveTo(2.9f, 4f, 2.01f, 4.9f, 2.01f, 6f)
                lineTo(2f, 18f); curveTo(2f, 19.1f, 2.9f, 20f, 4f, 20f)
                lineTo(20f, 20f); curveTo(21.1f, 20f, 22f, 19.1f, 22f, 18f)
                lineTo(22f, 6f); curveTo(22f, 4.9f, 21.1f, 4f, 20f, 4f); close()
                moveTo(20f, 8f); lineTo(12f, 13f); lineTo(4f, 8f); lineTo(4f, 6f)
                lineTo(12f, 11f); lineTo(20f, 6f); close()
            }
        }
    }

    val Phone: ImageVector by lazy {
        icon("Phone") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6.62f, 10.79f); curveTo(8.06f, 13.62f, 10.38f, 15.94f, 13.21f, 17.38f)
                lineTo(15.41f, 15.18f); curveTo(15.69f, 14.9f, 16.08f, 14.82f, 16.43f, 14.93f)
                curveTo(17.55f, 15.3f, 18.75f, 15.5f, 20f, 15.5f)
                curveTo(20.55f, 15.5f, 21f, 15.95f, 21f, 16.5f)
                lineTo(21f, 20f); curveTo(21f, 20.55f, 20.55f, 21f, 20f, 21f)
                curveTo(10.61f, 21f, 3f, 13.39f, 3f, 4f)
                curveTo(3f, 3.45f, 3.45f, 3f, 4f, 3f)
                lineTo(7.5f, 3f); curveTo(8.05f, 3f, 8.5f, 3.45f, 8.5f, 4f)
                curveTo(8.5f, 5.25f, 8.7f, 6.45f, 9.07f, 7.57f)
                curveTo(9.18f, 7.92f, 9.1f, 8.31f, 8.82f, 8.59f); close()
            }
        }
    }

    val QrCode: ImageVector by lazy {
        icon("QrCode") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 3f); lineTo(9f, 3f); lineTo(9f, 5f); lineTo(5f, 5f); lineTo(5f, 9f); lineTo(3f, 9f); close()
                moveTo(15f, 3f); lineTo(21f, 3f); lineTo(21f, 9f); lineTo(19f, 9f); lineTo(19f, 5f); lineTo(15f, 5f); close()
                moveTo(3f, 15f); lineTo(5f, 15f); lineTo(5f, 19f); lineTo(9f, 19f); lineTo(9f, 21f); lineTo(3f, 21f); close()
                moveTo(19f, 15f); lineTo(21f, 15f); lineTo(21f, 21f); lineTo(15f, 21f); lineTo(15f, 19f); lineTo(19f, 19f); close()
                moveTo(7f, 7f); lineTo(11f, 7f); lineTo(11f, 11f); lineTo(7f, 11f); close()
                moveTo(13f, 7f); lineTo(17f, 7f); lineTo(17f, 11f); lineTo(13f, 11f); close()
                moveTo(7f, 13f); lineTo(11f, 13f); lineTo(11f, 17f); lineTo(7f, 17f); close()
                moveTo(13f, 13f); lineTo(17f, 13f); lineTo(17f, 17f); lineTo(13f, 17f); close()
            }
        }
    }

    val Plug: ImageVector by lazy {
        icon("Plug") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(16f, 7f); lineTo(16f, 3f); lineTo(14f, 3f); lineTo(14f, 7f)
                lineTo(10f, 7f); lineTo(10f, 3f); lineTo(8f, 3f); lineTo(8f, 7f)
                lineTo(6f, 7f); lineTo(6f, 12.5f)
                curveTo(6f, 15.53f, 8.21f, 18.04f, 11f, 18.44f)
                lineTo(11f, 21f); lineTo(13f, 21f); lineTo(13f, 18.44f)
                curveTo(15.79f, 18.04f, 18f, 15.53f, 18f, 12.5f)
                lineTo(18f, 7f); close()
            }
        }
    }

    val Pin: ImageVector by lazy {
        icon("Pin") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 2f); curveTo(8.13f, 2f, 5f, 5.13f, 5f, 9f)
                curveTo(5f, 14.25f, 12f, 22f, 12f, 22f)
                reflectiveCurveTo(19f, 14.25f, 19f, 9f)
                curveTo(19f, 5.13f, 15.87f, 2f, 12f, 2f); close()
                moveTo(12f, 11.5f); curveTo(10.62f, 11.5f, 9.5f, 10.38f, 9.5f, 9f)
                reflectiveCurveTo(10.62f, 6.5f, 12f, 6.5f)
                reflectiveCurveTo(14.5f, 7.62f, 14.5f, 9f)
                reflectiveCurveTo(13.38f, 11.5f, 12f, 11.5f); close()
            }
        }
    }

    val Check: ImageVector by lazy {
        icon("Check") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(9f, 16.17f); lineTo(4.83f, 12f); lineTo(3.41f, 13.41f)
                lineTo(9f, 19f); lineTo(21f, 7f); lineTo(19.59f, 5.59f); close()
            }
        }
    }

    val HomeBolt: ImageVector by lazy {
        icon("HomeBolt") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 3f); lineTo(3f, 10.5f); lineTo(3f, 20f)
                curveTo(3f, 20.55f, 3.45f, 21f, 4f, 21f); lineTo(20f, 21f)
                curveTo(20.55f, 21f, 21f, 20.55f, 21f, 20f); lineTo(21f, 10.5f); close()
                moveTo(11f, 18.5f); lineTo(12f, 14f); lineTo(9.2f, 14f)
                lineTo(13f, 8f); lineTo(12f, 12.5f); lineTo(14.8f, 12.5f); close()
            }
        }
    }

    val BatterySide: ImageVector by lazy {
        icon("BatterySide") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 7f); curveTo(2.9f, 7f, 2f, 7.9f, 2f, 9f); lineTo(2f, 15f)
                curveTo(2f, 16.1f, 2.9f, 17f, 4f, 17f); lineTo(18f, 17f)
                curveTo(19.1f, 17f, 20f, 16.1f, 20f, 15f); lineTo(20f, 9f)
                curveTo(20f, 7.9f, 19.1f, 7f, 18f, 7f); close()
                moveTo(21f, 10.2f); lineTo(22.5f, 10.2f); lineTo(22.5f, 13.8f); lineTo(21f, 13.8f); close()
                moveTo(4f, 9f); lineTo(18f, 9f); lineTo(18f, 15f); lineTo(4f, 15f); close()
                moveTo(5.5f, 10.3f); lineTo(13.5f, 10.3f); lineTo(13.5f, 13.7f); lineTo(5.5f, 13.7f); close()
            }
        }
    }

    private inline fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
}
