// SecondCycleQuestRuntime is the sole quest heartbeat, including after reconnects.
var TncS2Guild = Java.loadClass('com.tnc.tnc.adventure.AdventureService')
PlayerEvents.loggedIn(function (event) { TncS2Guild.awardCertificate(event.player) })
