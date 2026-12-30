// A physical entrance and return key for the second-cycle story.
ItemEvents.rightClicked(event => {
  if (event.item.id !== 'kubejs:yan_waystone') return
  const player = event.player
  const command = String(player.level.dimension).includes('yan_sanctuary')
    ? `execute as ${player.username} run tnc yan leave`
    : `execute as ${player.username} run tnc yan enter`
  event.server.runCommandSilent(command)
  event.cancel()
})
