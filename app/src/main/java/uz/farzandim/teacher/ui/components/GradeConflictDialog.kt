package uz.farzandim.teacher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import uz.farzandim.teacher.data.model.GradeConflictItem
import uz.farzandim.teacher.ui.theme.*

@Composable
fun GradeConflictDialog(
    conflict: GradeConflictItem,
    isResolving: Boolean = false,
    onKeepLocal: () -> Unit,
    onAcceptRemote: () -> Unit
) {
    Dialog(
        onDismissRequest = { /* Modal: require user selection */ },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            shape = RoundedCornerShape(0.dp),
            color = CardBackground,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(HarvardCrimson)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = null,
                            tint = AmberBadge,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Sinxron konflikti",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = AmberBadge
                        )
                    }

                    Text(
                        text = "Baho boshqa joyda o'zgargan",
                        fontFamily = FontFamily.Serif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "${conflict.studentName} · ${conflict.subjectName} · ${conflict.gradeDate}, ${conflict.lessonNumber}-soat. Siz offline bo'lganingizda bu baho serverda o'zgartirilgan.",
                        fontSize = 13.sp,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(0.dp),
                            color = BlueBadgeBg,
                            border = BorderStroke(1.dp, BlueBadgeBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TELEFONDA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = BlueBadge
                                )
                                GradeCircleBadge(value = conflict.localValue, size = 40.dp)
                                Text(
                                    text = "Sizning kiritmangiz",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(0.dp),
                            color = RoseBadgeBg,
                            border = BorderStroke(1.dp, RoseBadgeBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "SERVERDA",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = RoseBadge
                                )
                                GradeCircleBadge(value = conflict.remoteValue, size = 40.dp)
                                Text(
                                    text = "Web / Admin",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    if (isResolving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = HarvardCrimson,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EditorialButton(
                                text = "Telefondagini saqlash",
                                style = EditorialButtonStyle.OXFORD,
                                onClick = onKeepLocal,
                                modifier = Modifier.fillMaxWidth()
                            )
                            EditorialButton(
                                text = "Serverdagini qabul qilish",
                                style = EditorialButtonStyle.OUTLINE,
                                onClick = onAcceptRemote,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
