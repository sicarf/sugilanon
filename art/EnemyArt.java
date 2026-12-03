package sugilanon.art;

import sugilanon.entity.*;
import sugilanon.enemy.*;
import sugilanon.player.*;

/**
 * PIXEL ART of the creatures, the dwende, items and projectiles.
 * Every picture faces RIGHT (the game flips it when it walks left).
 * '.' = transparent, letters = colours from the *_PAL string above each picture.
 */
public final class EnemyArt {
    private EnemyArt() { }

    // Aswang - 2 walking frames, 20x24
    public static final String ASWANG_PAL = "a=07040A b=1A1018 c=3E2C46 d=D2C8B4 e=0A060C f=FFDC3C g=FF4A1C h=968A7A i=F4EEDC j=A8101E k=5A0E1E l=36060F m=F0EAD4 n=E8E0CC";
    public static final String[][] ASWANG = {
        { // frame 0
            "......aabbbbbaa.....",
            ".....abbbbbbbbba....",
            "....abbcbbbbbbbba...",
            "...abbcbbbbdddbbba..",
            "...abbbbbedddddbea..",
            "..abbcbbbeeedeeebba.",
            "..abbbbbbefedefebba.",
            "..abbbbbdegedegedba.",
            "..abbbbbhhdddddddba.",
            "..abbbbbhhdddddddba.",
            "..abbbbbhieieieiea..",
            "..abbbbbhieieieiea..",
            "..abbbbbbeieieieia..",
            "..abbbbbbbjdddbja...",
            "..abbbbbbbjbbkdjda..",
            "..abbbbbllljbkkjdda.",
            "..abbblbllljbkkkdda.",
            "..abbblbjllkbjkkddda",
            "..abhblblllkkkkkkddm",
            "..abhblllklkkkkkkamm",
            "..abnnkalhlakdlalamm",
            "..annnalhkalaldkamam",
            "..annanaha.a.adaamam",
            ".ananannna...annamam"
        },
        { // frame 1
            "......aabbbbbaa.....",
            ".....abbbbbbbbba....",
            "....abbcbbbbbbbba...",
            "...abbcbbbbdddbbba..",
            "...abbbbbedddddbea..",
            "..abbcbbbeeedeeebba.",
            "..abbbbbbefedefebba.",
            "..abbbbbdegedegedba.",
            "..abbbbbhhdddddddba.",
            "..abbbbbhhdddddddba.",
            "..abbbbbhieieieiea..",
            "..abbbbbhieieieiea..",
            "..abbbbbbeieieieia..",
            "..abbbbbbbjdddbja...",
            ".ababablbbjbbkdjda..",
            ".abababllllbjkkddda.",
            ".abababllllbkkkjdda.",
            ".abababljllbkjkkddda",
            ".ababhbllllkkkkkkddm",
            ".ababhlllklkkkkkkamm",
            ".abaannlhkalkldkaamm",
            "..aannkalalakalalmam",
            "...annaha.a.a.adamam",
            "..anannna.....annmam"
        }
    };

    // Ghost - 2 floating frames, 18x22
    public static final String GHOST_PAL = "a=86B4F070 b=BCD6F6B8 c=070A1CE6 d=E6F2FFC8 e=78FFFF f=E8FFFF g=7C9AD2B8 h=050814F0 i=D8E8FFC8";
    public static final String[][] GHOST = {
        { // frame 0
            "........aaa.......",
            "......aabbbaa.....",
            ".....abbbbbbbaa..a",
            "....accddbbbcbdaad",
            "...abccccdcccbdaad",
            "...adcccddcccbbddd",
            "..abbcecddcecbbdda",
            "..abbcfcdbcfcbbbbb",
            "..abbcccbbcccggbbb",
            "..abbbbbbhbggggbba",
            "..abbbbbihigggbbba",
            ".abbbbbhhhhhggbbga",
            "abbbbbbhhhhhggggga",
            "bbbbbbbhhhhhggggga",
            "ddbbbbbbhhhbggggga",
            "ddbbbbbbbhbbggggga",
            "dbdbbbbbbbbbgggggg",
            "dbdbbbbbbbbbgggggg",
            "agbgbgbgbgbgbgbgbg",
            "agbgbgbgbgbgbgbgbg",
            ".abgbabgbabgbabgba",
            "..agbaagbaagbaagba"
        },
        { // frame 1
            "........aaa.......",
            "......aabbbaa.....",
            ".....abbbbbbba....",
            "....accddbbbcba..a",
            "...abccccdcccbdaad",
            "...adcccddcccbdaad",
            "..abbcecddcecbbddd",
            "..abbcfcdbcfcbbdda",
            "..abbcccbhcccgggbb",
            "..abbbbbhhhggggbbb",
            "..abbbbhihihggbbba",
            ".abbbbbhhhhhggbbga",
            ".abbbbbhhhhhggggga",
            "abbbbbbhhhhhggggga",
            "bbbbbbbhhhhhggggga",
            "ddbbbbbbhhhbggggga",
            "ddbbbbbbbhbbgggggg",
            "dbdbbbbbbbbbgggggg",
            "dgdgbgbgbgbgbgbgbg",
            "agbgbgbgbgbgbgbgbg",
            "agagbgagbgagbgagbg",
            "agaabgaabgaabgaabg"
        }
    };

    // Baboy ramo - 2 gallop frames, 28x20
    public static final String BOAR_PAL = "a=0C0808 b=B89878 c=1C1214 d=62463A e=8E6A56 f=3E2A24 g=0A060C h=C01822 i=FF3A1E j=E0E0E878 k=F6EED4 l=E0E0E8B4 m=A8846E n=8E6A58 o=1A1214 p=E8DCC0";
    public static final String[][] BOAR = {
        { // frame 0
            ".abcbcccccbcbbbca...........",
            ".accccccdcccccccaa.a........",
            "abcccceccccdccccbbafa.......",
            "accdcccccccccccdccdafa......",
            "acdcccccccccccccccddddaa....",
            ".acccccceeeccccccddgdddda...",
            ".acccdeeeeedddccddddgggdhaa.",
            ".accddddddddddddddddgigghaja",
            ".adddddddffffffdddddddddkdal",
            ".addddfffffffffddddddddmkmmk",
            "..addffffffffffddddddddknngk",
            "..adffffffffffffdddddddkknnk",
            "...aafffffffffffdddddddkknnk",
            "...afffffffffffffddddgkkkgkk",
            "...affaadffffffffffddgkkggkk",
            "..afffaaddaaaaaaaffaadkkaakk",
            "..affa.addda....afffaddda.aa",
            ".afffa..adda.....affaaddda..",
            ".affa...adda.....afffaoppa..",
            "aoppa..aoppa.....aoppaaaa..."
        },
        { // frame 1
            ".abcbcccccbcbbbca...........",
            ".accccccdcccccccaa.a........",
            "abcccceccccdccccbbafa.......",
            "accdcccccccccccdccdafa......",
            "acdcccccccccccccccddddaa....",
            ".acccccceeeccccccddgdddda.a.",
            ".acccdeeeeedddccddddgggdhaja",
            ".accddddddddddddddddgigghaal",
            ".adddddddffffffdddddddddkdah",
            ".addddfffffffffddddddddmkmmk",
            "..addffffffffffddddddddknngk",
            "..adffffffffffffdddddddkknnk",
            "...aafffffffffffdddddddkknnk",
            "....affffffffffffddddgkkkgkk",
            "....afffdfffffffffaddgkkggkk",
            ".....afdddaaaaaaffaaddkkaakk",
            ".....afdda....afffa.adda..aa",
            ".....addda....affa..addda...",
            ".....addpa....affa...adda...",
            "....aoppa....aoppa..aoppa..."
        }
    };

    // Tikbalang - 2 stride frames, 20x32
    public static final String TIKBALANG_PAL = "a=0A0608 b=4E362C c=140E12 d=7A5646 e=0A060C f=FF3A1E g=FFB040 h=F6EFD8 i=A8101E j=5E4638 k=3E2C24 l=261A16 m=E8E0C8 n=100A0C";
    public static final String[][] TIKBALANG = {
        { // frame 0
            "..aaaaaa..ababa.....",
            ".accccccaaaadada....",
            ".accccccccddeedda...",
            "..aaaaacccdddeeeea..",
            ".aaaccccccdddefgdda.",
            "accccccccadddeeeddda",
            "accccaaaccddddddddea",
            ".aaaaaccccdddddddded",
            "..aacccccccddddddddb",
            ".acccccacccbbbbbbbbb",
            ".acccaccccccbhehehea",
            "..aaacccccccbeheheha",
            "...acccccccbbbaaiaa.",
            "...accacccbbbbjjia..",
            "....aaccckjjjjjja...",
            ".....acckkkkkkjja...",
            "....accckkjjjjjjja..",
            "....acckkkkkkkjjja..",
            ".....aakkkjjjjjjja..",
            "......akkkkkkkjjjja.",
            ".....akkkkjjjjjajja.",
            ".....akkkkkkkkjajja.",
            ".....akkkllllllajja.",
            ".....akkallllllajjja",
            "....akkkkkkaajjaajja",
            "....akkakka.ajjjamja",
            "....akkkkka..ajjama.",
            "....amkkka..ajjjmmma",
            "...ammakkka.ajjammma",
            "...ammaakkaajjjammma",
            "..ammmnnnnannnnaaaa.",
            "...aaannnnannnna...."
        },
        { // frame 1
            "..........ababa.....",
            "..aaaaaaaaaadada....",
            ".accccccccddeedda...",
            ".accccccccdddeeeea..",
            "..aaaaccccdddefgdda.",
            ".aacccccccdddeeeddda",
            "accccccaccddddddddea",
            "acccaaacccdddddddded",
            ".aaaaccccccddddddddb",
            "..accccccccbbbbbbbbb",
            ".accccacccccbhehehea",
            ".accaaccccccbeheheha",
            "..aaaccccccbbbaaiaa.",
            "...accccccbbbbjja...",
            "...accccccjjjjjjia..",
            "....aaccckkkkkjja...",
            "....accckkjjjjjjja..",
            "....acckkkkkkkjjja..",
            "....acckkkjjjjjjjja.",
            ".....akkkkkkkkjajja.",
            ".....akkkkjjjjjajja.",
            ".....akkkkkkkkjajjja",
            "....akkkkllllllaajja",
            "....akkaallllllaajjj",
            "....akka.aajjaa..ajj",
            "...akkka.ajjjka..amj",
            "...akka..ajjkka..ama",
            "...amka..ajjjka.ammm",
            "..amma....ajjja.ammm",
            "..amma...akkjjaaammm",
            ".ammma..annnnnnnaaaa",
            "..aaa...annnnnnna..."
        }
    };

    // Manananggal - 3 wing frames, 26x26
    public static final String MANANGGAL_PAL = "a=0A060C b=F4EAD2 c=140A14 d=9A2A60 e=D8C4B6 f=5E1240 g=FFDC3C h=FF3A1E i=D0B8A6 j=F6EFD8 k=98847A l=A8101E m=8C1A30 n=C4304C o=E8E0CC";
    public static final String[][] MANANGGAL = {
        { // frame 0
            ".a..........aaa..........a",
            "aba.......aacccaa.......ab",
            "ada......accccccca......ad",
            ".ada....accceeeccca....ada",
            ".afda...acceeeeecca...adfa",
            "..afdaaaccageegacccaaadfa.",
            ".abadddacchaeeaheccadddaba",
            ".addffidcceeeeeeeccciffdda",
            "..afiificceeeeeeecccfiifa.",
            "...affiicccjajaecccciffa..",
            "....afffcccajajeciccffa...",
            ".....affckkeleeeeeccfa....",
            ".....affckkeleeeeeccfa....",
            ".....aicckkkkkkkeeccca....",
            "......acckkeeeeeeefcca....",
            "......acckkkkkkkeffcca....",
            "......acckkeeeeeefacca....",
            "......acckkeeeeeeaacca....",
            "......accamnmomnmaacca....",
            "......accamnmomnmaacca....",
            "......accamnmomnmaacca....",
            ".......aa.anmomama.aa.....",
            "..........anaomama........",
            "..........anaoaama........",
            "..........alaoa.a.........",
            "...........aala..........."
        },
        { // frame 1
            "............aaa...........",
            "..........aacccaa.........",
            ".........accccccca........",
            "........accceeeccca.......",
            "........acceeeeecca.......",
            ".a.....accageegaccca.....a",
            "aba....acchaeeahecca....ab",
            "addaaa.acceeeeeeecccaaaadd",
            ".afdddaacceeeeeeecccadddfa",
            ".afffiddcccjajaeccccdifffa",
            ".abfffficccajajecdccffffba",
            ".adddiiickkeleeeeecciiddda",
            "..afffffckkeleeeeeccffffa.",
            "...affffckkkkkkkeeccfffa..",
            "....affcckkeeeeeeecccfa...",
            ".....afcckkkkkkkeffcca....",
            ".....aicckkeeeeeeffcca....",
            "......acckkeeeeeeaacca....",
            "......accamnmomnmaacca....",
            "......accamnmomnmaacca....",
            "......accamnmomnmaacca....",
            "......accamamomna.acca....",
            ".......aaamamomna..aa.....",
            "..........almoma..........",
            "...........aaoma..........",
            "............ala..........."
        },
        { // frame 2
            "............aaa...........",
            "..........aacccaa.........",
            ".........accccccca........",
            "........accceeeccca.......",
            "........acceeeeecca.......",
            ".......accageegaccca......",
            ".......acchaeeahecca......",
            ".......acceeeeeeeccca.....",
            ".......acceeeeeeeccca.....",
            ".......acccjajaecccca.....",
            ".a..aaaacccajajecdccaaa..a",
            "abaaddddckkeleeeeeccdddaab",
            "adddiiffckkeleeeeeccfiiddd",
            ".afffffickkkkkkkeeccfffffa",
            ".afffiicckkeeeeeeecccifffa",
            ".abiiffcckkkkkkkeficcfiiba",
            ".adddffcckkeeeeeeficcfddda",
            "..affffcckkeeeeeeffccfffa.",
            "...afffccfmnmomnmffccffa..",
            "....aficcamnmomnmaaccfa...",
            ".....aiccamnmomnmaacca....",
            "......accamnaomnmaacca....",
            "......accamlaoanmaacca....",
            ".......aaamaaoana..aa.....",
            ".........amaaoana.........",
            "..........a.alaa.........."
        }
    };

    // Kapre (boss) - 2 walking frames, 44x56
    public static final String KAPRE_PAL = "a=070404 b=3E2A22 c=120A0A d=2C1C18 e=58586080 f=6A6A76 g=0E0808 h=80808C i=FF5A1E j=FFE27A k=FFF6C8 l=9C9CA8 m=5A3C30 n=B4B4C0 o=F0E6C8 p=FF7A1C q=FFD24A r=B0804A s=FFF0A0 t=8A5A30 u=2C6A38 v=4AA04E w=4C3228 x=1A100E y=140C0A z=D8CDB0 A=FF9A2C";
    public static final String[][] KAPRE = {
        { // frame 0
            "............................................",
            "....................aaaaa...................",
            "..............aaaaaabbbbbaaaaaa.............",
            ".............accccccccccccccccca..........aa",
            ".............acccdccdccdccccccca.........aee",
            ".............acccdcddccdcdccccca.........aee",
            "............acadcdcccdddcdcdcdca........affa",
            "............acddcddccdddcdddcdca........affa",
            "............acdggggggggggggggdca.........aah",
            ".............adggijiggggijiggdda..........ah",
            ".............abggiikggggiikggdba.........all",
            ".............abbdddddmmmdddddbba.........all",
            ".............abbbddddmmmddddbbba........anna",
            "..............abbbbbdmmmdbbbbba.........anna",
            "..............abbboobmmmboobbbaaaaaaaaaapqpa",
            "........aaaaa..abgoogggggorrrrrrrrrrrrrrppsa",
            "......aadddddaa.agoogggggottttttttttttttpppa",
            ".....adddddddddaagogggggggogaadddddddddapppa",
            "....adddduddddddddddbbbbbdddddudddddddddaaa.",
            "..aaadddduddduddddddddduvddwdduddddudddwaa..",
            ".axxdddwdudddudwwdwdddwugddwdwuddddudddwdda.",
            ".axxgddwwudddudwwdwdgdvvggdddwuddddudwdwdda.",
            ".axggddduwdduvdwddwdgddddgdgdudddduddwdddda.",
            ".axggddguvddudwwgdddgddddddgdudwwguvwdwddda.",
            ".axgxddguxxvvdwwggdddddddddgduvwwgudwwwdwwa.",
            ".axxgxdvvxwwgddwggdddwdddddggudddvvddwwwwwa.",
            ".axxgxxxxxwwdddgwgdddwdddddgvvddddgddgwwdwa.",
            ".axxxwxxxxgxdddddddddddddddwddddgdgdwgdwgda.",
            ".axxxwxxxxgxdddwdddddddddddwddddgdgdwdddgda.",
            ".axxxwxxxxwxdddwddddwddddddwddddgdwgdddddda.",
            ".axxxxxxxxwxddddddddwddddgddddwddwdgdddwdda.",
            ".axxxwxxxxwxgggddddgdddddgddwdwddwdgdddwgda.",
            ".axxxwxxwxgxgggwdddgwddwdgddwwwdddgddgddgda.",
            ".axxwxxxwxgxdggwdddgwdgwdddddwddddgdwgdddda.",
            ".axxwxxxxxxxdddwddddwdgddddddddwddwdwddddda.",
            ".axxxxxxxxxxdddddddddddwddddgddwddwdwdgddda.",
            ".axxxxxxxxxxdddwdddddddwddddggddddwdwdgddda.",
            ".axxxxxxxxxxdddwddddwdddwdddggddddddwdgddda.",
            ".axxxxxwxxdddddwgdddwdddwwdddgddddddwdgdwda.",
            "axxgxxgwxxddddddgdddwwddwwdddddgddddddddwdda",
            "axxgxxgwxxddddwdddddgwgddddddgdgdddwdddddddd",
            "xxxwxxxxxxxxxxwxxxaagwgaaaaddgdgddxwxdxdxddd",
            "xxxwxxxxxxxxxxxxxxaagaa...addgddddxwxgxdxgdd",
            "xxxwxxxxxxxgxgxxxxa.a.....adddddddxdxgxdxgdd",
            "axxwxxxxxxxgxgxxxxa.......awddddddxdwdxdxddd",
            "axxwxxxxxxxwxgxxxxa.......awddwdddddwddddddd",
            ".axxxxxxxxxwxxxxxxa.......awddwdwdddwddddddd",
            "..aaxxxaaxxwxxxxwxa.......adgdddwdddwdddddda",
            "....aaa.axxxxxxxwxa.......adgddgwddddgddwda.",
            "........axxxxxxwwxa.......addddgdddddgdwwa..",
            "........axxxxxxwxxa.......addddgddddggawwa..",
            ".......aaxgxxxxwxwaa......adgdddddddgaaaa...",
            "......ayyygyyyyyywyya....axxggxxxwxxgxxxa...",
            "......ayyygyyyyyywyya....axxxgxxxwxxxxxxa...",
            "......ayyyyyyyyyyyyya....axxxxxxxwxxxxxxa...",
            "......ayzyyzyyzyyyyya....axxzxxzxxzxxxxxa..."
        },
        { // frame 1
            "............................................",
            "....................aaaaa...................",
            "..............aaaaaabbbbbaaaaaa.............",
            ".............accccccccccccccccca...........a",
            ".............accccccccdccdccacca..........ae",
            "..............acdccdccdcddccdca...........ae",
            "..............acdccdccdcccdddca..........aff",
            ".............adcdccdcdddccdddcda.........aff",
            ".............adggggggggggggggdda........ahha",
            ".............adggijiggggijiggdda........ahha",
            ".............abggiikggggiikggdba.........aal",
            ".............abbdddddmmmdddddbba..........al",
            ".............abbbddddmmmddddbbba.........ann",
            "..............abbbbbdmmmdbbbbba.........aann",
            "..............abbboobmmmboobbbaaaaaaaaaaAqAa",
            "........aaaaa..abgoogggggorrrrrrrrrrrrrrAAsa",
            "......aadddddaa.agoogggggottttttttttttttAAAa",
            ".....adddddddddaagogggggggogaadddddddddaAAAa",
            "....adddduddddddddddbbbbbdddddudddddddddaaa.",
            "..aaaddddudddudddwddddduvddwdduddddudddwaa..",
            ".axxdddwdudddudwwwwdddwudddwdwuddddudddwdda.",
            ".axxgddwwudddudwwwwdgdvvdgdddwuddddudwdwdda.",
            ".axxgddduwdduvdwddwdgddddgdddudddduddwdddda.",
            ".axwgddguvddudwwgdddgddddddddudwwguvwdwddda.",
            ".axwxddguxxvvdwwggdddddddddgduvwwgudwwwdwwa.",
            ".axxgxdvvxwwgddwggdddwdddddggudddvvddwwwwwa.",
            ".axxgxxxxxwwdddgwgdddwdddddgvvdddddddgwwgwa.",
            ".axxxwxxxxxxdddgdddddddddddwddddgdddwgdwgda.",
            ".axxxwxxxxxxdddgdddddddddddwddddgdddwdddgda.",
            ".axxxwxxxxwxdddgddddwddddddwddddgddgdddddda.",
            ".axxxxxxxxwxddddddddwdddddddddwddwwgdddwdda.",
            ".axxxwxxxxwxggdddddgdddgddddwdwddwwgdddwgda.",
            ".axxxwxxwxgxggdwdddgwddgddddwwwdddgddgddgda.",
            ".axxwxxxwxgxdgdwdddgwdgwdddddwddddgdwgdddda.",
            ".axxwxxxxxxxdddwddddwdgddwdddddwddwdwddddda.",
            ".axxxxxxxxgxdddddddddddwdwddgddwddwdwdgddda.",
            ".axxxxxxxxgxdddddddddddwdwddggddddwdwdgddda.",
            ".axxxxxxxxgxddddddddwdddwdddggddddddwdgddda.",
            ".axxxxxwxxddddddgdddwdddwwdddgddddddwdgdwda.",
            "axxgxxxwxxddddddgdddwdddwwdddddgddddddddwdda",
            "axxgxxxwxxddddwdddddwdgddddddddgdddwdddddddd",
            "xxxwxxxxxxxxxxwxxwxxwagaaaaadddgddxwxdxdxddd",
            "xxxwxxxxxxxxxxxxxwxxa.a....addddddxwxgxdxgdd",
            "xxxwxxxxxxxgxgxxxxxxa......addddddxdxgxdxgdd",
            "axxwxxxxxxagxgxxxxxxa......addddddxdwdxdxddd",
            "axxwxxxxxxaxxgxxxxxxa......addwdddddwddddddd",
            ".axwxxxxxaaxxxxxxxxxa......addwdwdddwddddddd",
            "..aaxxxaa.axxxxxwxxxa......agdddwdddwdddddda",
            "....aaa...axxxxxwxxxa......agddgwddddgdddda.",
            "..........axxxxwwxwxa......addwgdddddgdwaa..",
            "..........axxxxwxxwxa......addwgddddggawa...",
            ".........aaxxxxwxwwxaa.....agdwdddddgdaaa...",
            "........ayyyyyyyywyyyya...axggxxxxxxgxxxxa..",
            "........ayyyyyyyywyyyya...axxgxxxxxxxxxxxa..",
            "........ayyyyyyyyyyyyya...axxxxxxxxxxxxxxa..",
            "........ayzyyzyyzyyyyya...axxzxxzxxzxxxxxa.."
        }
    };

    // Training dummy, 14x24
    public static final String DUMMY_PAL = "a=1A0E06 b=E2C46A c=CFAE72 d=2A1A0E e=9A7040 f=7A5430 g=B83A3A h=F0F0F0 i=54381E";
    public static final String[][] DUMMY = {
        { // frame 0
            "..ababaababa..",
            "..abbbbbbbba..",
            "..abbbbbbbba..",
            "...accccccca..",
            "..accdcccdcca.",
            "..acccdcdccca.",
            "..accdcccdcca.",
            "...acdddddca..",
            "...accccccca..",
            ".aaaaacccaaaa.",
            "aeeeeeeeeeeeea",
            "affffffffffffa",
            ".aaaaagggaaaa.",
            "....aghhhga...",
            "...aghhghhga..",
            "...aghggghga..",
            "...aghhghhga..",
            "....aghhhga...",
            ".....aggga....",
            ".....aifa.....",
            "...aaaifaaa...",
            "..affffffffa..",
            "..aiiiiiiiia..",
            "..aiiiiiiiia.."
        }
    };

    // Dwende - 2 idle frames, 16x20
    public static final String DWENDE_PAL = "a=1C0E12 b=C8283A c=E85A68 d=9A1C2C e=F2C79C f=16121E g=E8907A h=F0A898 i=D4CEC0 j=F4F0E6 k=5A3A20 l=3FB060 m=FFE27A n=2F8A4A o=7E5230 p=F2C444 q=FFF6C8 r=FFC24A";
    public static final String[][] DWENDE = {
        { // frame 0
            "........abbba...",
            "......aabbba....",
            ".....abbbbba....",
            "....accbbbba....",
            "....abbbbbbba...",
            "..aabbbbbbbba...",
            ".addddddddddda..",
            ".adddddeeeddda..",
            "aeaaabeeeeeaaea.",
            ".aeaaeefefggga..",
            "..a.aeeeeeggha..",
            "...aiijjjjjjja..",
            "...aiijjjjjjjaa.",
            "...aiijjjjjjkkka",
            "...allllllllammm",
            "...anooopoonamqm",
            "...annnnnnnnammm",
            "....akkkjkkkkkaa",
            "....akkkakkkka..",
            ".....aaa.aaaa..."
        },
        { // frame 1
            "........abbaba..",
            "......aabbbaa...",
            ".....abbbbba....",
            "....accbbbba....",
            "....abbbbbbba...",
            "..aabbbbbbbba...",
            ".addddddddddda..",
            ".adddddeeeddda..",
            "aeaaabeeeeeaaea.",
            ".aeaaeefefggga..",
            "..a.aeeeeeggha..",
            "...aiijjjjjjja..",
            "...aiijjjjjjjaa.",
            "...aiijjjjjjkkka",
            "...allllllllarrr",
            "...anooopoonarqr",
            "...annnnnnnnarrr",
            "....akkkjkkkkkaa",
            "....akkkakkkka..",
            ".....aaa.aaaa..."
        }
    };

    // HP potion, 8x10
    public static final String POTION_HP_PAL = "a=14101C b=D8A868 c=B88850 d=D8E4F0 e=D8283C f=FF7A88 g=FFFFFF h=941826";
    public static final String[][] POTION_HP = {
        { // frame 0
            "..abca..",
            "..acca..",
            "..adda..",
            ".aeeeea.",
            "aeeeefea",
            "aefegeea",
            "aefgggea",
            "ahhhghha",
            "ahhhhhha",
            ".ahhhha."
        }
    };

    // Mana potion, 8x10
    public static final String POTION_MP_PAL = "a=14101C b=D8A868 c=B88850 d=D8E4F0 e=2C58E0 f=88B4FF g=FFFFFF h=B8D8FF i=1C3AA0";
    public static final String[][] POTION_MP = {
        { // frame 0
            "..abca..",
            "..acca..",
            "..adda..",
            ".aeeeea.",
            "aeeeefea",
            "aefegeea",
            "aefghgea",
            "aiiigiia",
            "aiiiiiia",
            ".aiiiia."
        }
    };

    // XP orb - 2 sparkle frames, 8x8
    public static final String XP_ORB_PAL = "a=A8641E b=FFF6C8 c=FFD23C d=FFFFFF e=FFF0A0 f=FFE98A";
    public static final String[][] XP_ORB = {
        { // frame 0
            "........",
            "..aaaa..",
            ".abccca.",
            ".acdcca.",
            ".acccca.",
            ".acccca.",
            "..aaaa..",
            "........"
        },
        { // frame 1
            "..aea...",
            "..aaaa..",
            "aabfffaa",
            "eafdffae",
            "aaffffaa",
            ".affffa.",
            "..aaaa..",
            "..aea..."
        }
    };

    // Holy water bottle, 8x9
    public static final String HOLY_WATER_PAL = "a=1A2C50 b=D8C090 c=D8F0FF d=7AC8F8 e=E8FCFF f=FFFFFF g=4C98D8";
    public static final String[][] HOLY_WATER = {
        { // frame 0
            "..abba..",
            "..abba..",
            ".acccca.",
            "adddddda",
            "adedfdda",
            "adefffda",
            "agggfgga",
            "agggggga",
            ".aaaaaa."
        }
    };

    // Garlic, 8x8
    public static final String GARLIC_PAL = "a=5A5640 b=9AB860 c=F4F0E0 d=CFC8B0 e=D8D2BC f=FFFFFF";
    public static final String[][] GARLIC = {
        { // frame 0
            "...aba..",
            "...aba..",
            ".aacdca.",
            "acefdcea",
            "acecdcec",
            "acecdcec",
            ".aecdcea",
            "..acdca."
        }
    };

    // Slash wave, 14x16
    public static final String WAVE_PAL = "a=1C88D0 b=58D8FF c=FFFFFF d=0C4A8A";
    public static final String[][] WAVE = {
        { // frame 0
            "abbcdd........",
            "ddabbcddd.....",
            "..ddabbcbd....",
            "....dabbcbd...",
            ".....dabbcbd..",
            "......dabbcbd.",
            ".......dabbcbd",
            ".......dabbcbd",
            ".......dabbcbd",
            ".......dabbcbd",
            "......dabbcbd.",
            ".....dabbcbd..",
            "....dabbcbd...",
            "..ddabbcbd....",
            "ddabbcddd.....",
            "abbcdd........"
        }
    };

}
