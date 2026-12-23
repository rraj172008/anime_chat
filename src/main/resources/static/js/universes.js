/* The worlds of Story Mode. key must match "universe" in the story files. fx is the weather drawn over the pictures. */
window.UNIVERSES = [
  { key: 'aot', name: 'Attack on Titan', tag: 'Walls, wings, and the world beyond them.', art: 'walls-dusk', map: 'walls-dusk', color: '#e4573d', fx: 'embers' },
  { key: 'naruto', name: 'Naruto', tag: 'A hidden village and a promise you cannot break.', art: 'leaf-village', map: 'moon-rooftop', color: '#ff8b2e', fx: 'leaves' },
  { key: 'onepiece', name: 'One Piece', tag: 'A straw hat, a small ship, and a very large sea.', art: 'ship-dawn', map: 'sea-storm', color: '#38a9d8', fx: 'spray' },
  { key: 'demonslayer', name: 'Demon Slayer', tag: 'Cold steel under purple flowers.', art: 'wisteria-night', map: 'wisteria-night', color: '#a87bf5', fx: 'petals' },
  { key: 'jjk', name: 'Jujutsu Kaisen', tag: 'Curses live where people are afraid.', art: 'neon-crossing', map: 'neon-crossing', color: '#ec4a9a', fx: 'motes' },
  { key: 'wild', name: 'Wild Card', tag: 'Any world you like. The AI writes it for you.', art: 'wildcard-gate', map: 'wildcard-gate', color: '#53d3ee', fx: 'motes' },
];
window.artUrl = (a) => '/img/scenes/' + a + '.webp';
