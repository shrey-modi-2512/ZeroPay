package com.zeropay.app.presentation.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.zeropay.app.R
import com.zeropay.app.presentation.ManualPayViewModel
import java.math.BigDecimal
import java.time.*
import kotlinx.coroutines.launch

private val ink = Color(0xFF101520)
private val snow = Color(0xFFF5F6F8)
private val ruby = Color(0xFFAB0826)
private val cherry = Brush.linearGradient(listOf(Color(0xFFFF8B7D), ruby, Color(0xFF320412), Color(0xFFD62539), Color(0xFFFFC2B0)))

@Composable
fun Kitten(size: Int, flying: Boolean = false) {
    val loop = rememberInfiniteTransition(label="Float")
    val y by loop.animateFloat(-1f,1f,infiniteRepeatable(tween(1500),RepeatMode.Reverse),label="Kitten")
    Image(painterResource(if(flying) R.drawable.rocket else R.drawable.kitten), null,
        Modifier.size(size.dp).graphicsLayer { translationY = y * this.size.height * .025f; rotationZ = 2*y })
}

@Composable
fun Welcome(open: () -> Unit) {
    val pager = rememberPagerState(pageCount = {3})
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize().background(cherry).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(vertical=24.dp)) {
        Text("ZeroPay",Modifier.padding(horizontal=26.dp),fontSize=30.sp,fontWeight=FontWeight.Bold,color=Color.White)
        Spacer(Modifier.height(36.dp))
        HorizontalPager(state=pager, contentPadding=PaddingValues(horizontal=55.dp),pageSpacing=14.dp) { n ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(Color.White.copy(alpha=.13f)).padding(16.dp),
                horizontalAlignment=Alignment.CenterHorizontally) {
                Text(listOf("Pay offline","Review payments","Track spending")[n],color=Color.White,fontSize=19.sp)
                Box(Modifier.graphicsLayer { rotationZ = if(n==1) 7f else 0f }) { Kitten(208,n==2) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement=Arrangement.Center) {
            repeat(3) { n -> Box(Modifier.padding(3.dp).size(if(n==pager.currentPage) 22.dp else 6.dp,6.dp)
                .background(Color.White.copy(alpha=if(n==pager.currentPage) 1f else .45f),CircleShape)) }
        }
        Column(Modifier.padding(horizontal=26.dp)) {
            Text(listOf("Pay without\nmobile data.","Know what\nwent through.","See where\nit goes.")[pager.currentPage],fontSize=44.sp,lineHeight=45.sp,letterSpacing=(-1.6).sp,color=Color.White)
            Text(listOf("Use *99# with a supported SIM and cellular signal.","Check your bank before marking a payment complete.","Explore daily, weekly and monthly expenses.")[pager.currentPage],Modifier.padding(vertical=15.dp),color=Color.White)
            Button(onClick=open,modifier=Modifier.fillMaxWidth().height(56.dp),colors=ButtonDefaults.buttonColors(containerColor=ink, contentColor=Color.White)) { Text("Go to app    →") }
            if(pager.currentPage<2) TextButton(onClick={scope.launch {pager.animateScrollToPage((pager.currentPage+1).coerceAtMost(2))}},modifier=Modifier.align(Alignment.CenterHorizontally)){Text("Next tip",color=Color.White)}
        }
    }
}

@Composable
fun CatHome(vm:ManualPayViewModel, go:(String)->Unit) {
    val rows by vm.transactions.collectAsState()
    val today=LocalDate.now()
    val spent=rows.filter { it.counted() && it.kind!="INCOME" && Instant.ofEpochMilli(it.timestamp).atZone(ZoneId.systemDefault()).toLocalDate()==today }
        .fold(BigDecimal.ZERO){sum,r->sum+r.value()}
    val pending=rows.count {it.status in listOf("UNKNOWN","PENDING")}
    Column(Modifier.fillMaxSize().background(snow).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(Color(0xFF171619))) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart=34.dp,bottomEnd=34.dp)).background(cherry).statusBarsPadding().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally){
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                    Kitten(44)
                    Text("ZeroPay",Modifier.weight(1f),fontWeight=FontWeight.Bold,color=Color.White,fontSize=21.sp)
                    IconButton(onClick={go("settings")}) { Icon(Icons.Default.Settings,"Settings", tint=Color.White) }
                }
                Text("SPENT TODAY",color=Color.White,fontSize=11.sp,letterSpacing=2.sp)
                Text(money(spent),fontSize=38.sp,lineHeight=46.sp,color=Color.White)
                Text(if(pending>0) "$pending awaiting review" else "Recorded expenses",color=Color.White,fontSize=13.sp)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(Color(0xFF3F0010),Color(0xFFDB1325),Color(0xFFFF7167)))).clickable{go("pay")}.padding(horizontal=18.dp),verticalAlignment=Alignment.CenterVertically){
                    Column(Modifier.weight(1f)){Text("Offline UPI",fontSize=21.sp,color=Color.White); Text("Manual · *99#",color=Color.White)}
                    Kitten(104)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical=18.dp),horizontalArrangement=Arrangement.SpaceEvenly){
                listOf(Triple("pay","Send",Icons.Default.Send), Triple("scan","Scan",Icons.Default.QrCodeScanner), Triple("expenses","Expenses",Icons.Default.BarChart), Triple("history","History",Icons.Default.History)).forEach { (route,label,icon) ->
                    Column(Modifier.clickable{go(route)}, horizontalAlignment=Alignment.CenterHorizontally){
                        Icon(icon,label,Modifier.background(Color(0xFF322F32),CircleShape).padding(14.dp),tint=Color.White)
                        Text(label,Modifier.padding(top=6.dp),color=Color.White,fontSize=12.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(snow,RoundedCornerShape(topStart=30.dp,topEnd=30.dp)).padding(horizontal=22.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Recent",Modifier.weight(1f),fontSize=22.sp,color=ink,fontWeight=FontWeight.Bold)
                TextButton(onClick={go("history")}){Text("See all  →",color=ruby)}
            }
        }
        if(rows.isEmpty()) Text("Your first payment or expense will appear here.",Modifier.padding(22.dp),color=ink)
        rows.take(5).forEach { r ->
            Row(Modifier.fillMaxWidth().clickable{go("history")}.padding(horizontal=22.dp,vertical=10.dp),verticalAlignment=Alignment.CenterVertically) {
                Text(r.category.take(1),Modifier.background(Color(0xFFFFE0DB),CircleShape).padding(14.dp),color=ruby)
                Column(Modifier.weight(1f).padding(horizontal=12.dp)){
                    Text(r.category,color=ink,maxLines=1,overflow=TextOverflow.Ellipsis)
                    Text(r.statusLabel(),color=Color(0xFF66616A),fontSize=12.sp)
                }
                Text(money(r.value()),color=if(r.kind=="INCOME") Color(0xFF126A4B) else ruby)
            }
        }
    }
}
