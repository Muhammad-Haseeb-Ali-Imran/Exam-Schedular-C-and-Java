// ============================================================================
//  Clash-Free Exam Scheduler  (C++17)
//  Graph coloring: DSATUR (main) vs Welsh-Powell (baseline)
//
//  Constraints handled
//   HARD  1. No student has two exams in the same slot        (graph coloring)
//   HARD  2. Room capacity: every student gets a seat; one course per room
//            per slot; a big course may be split across several rooms
//   HARD  3. Max exams per student per day (default 2)
//   SOFT  4. Avoid back-to-back exams for the same student in one day
//   SOFT  5. Use as few slots as possible (compact timetable)
//
//  Build :  g++ -O2 -std=c++17 -o exam_scheduler exam_scheduler.cpp
//  Make synthetic data :
//           ./exam_scheduler gen <students> <courses> [seed]
//  Run :
//           ./exam_scheduler run enrollments.csv rooms.csv [days] [slotsPerDay]
//                                [maxPerDay] [allowSplit 1/0]
//
//  enrollments.csv : StudentID,CourseCode      (header optional)
//  rooms.csv       : RoomName,Capacity         (header optional)
// ============================================================================
#include <bits/stdc++.h>
using namespace std;
 
using Alloc = vector<pair<int, int>>;  // (room index, seats used)
 
struct Room { string name; int cap; };
 
struct Config {
    int days = 10;
    int spd = 3;          // slots per day
    int maxPerDay = 2;    // max exams per student per day
    bool allowSplit = true;
    int slots() const { return days * spd; }
};
 
struct Problem {
    vector<string> courseName, studentName;
    vector<vector<int>> courseStudents, studentCourses, adj;
    vector<Room> rooms;
    int V() const { return (int)courseName.size(); }
    int S() const { return (int)studentName.size(); }
    int size(int c) const { return (int)courseStudents[c].size(); }
};
 
// ------------------------------- helpers -----------------------------------
static string trim(const string& s) {
    size_t a = s.find_first_not_of(" \t\r\n");
    if (a == string::npos) return "";
    size_t b = s.find_last_not_of(" \t\r\n");
    return s.substr(a, b - a + 1);
}
static string lower(string s) {
    for (auto& ch : s) ch = (char)tolower((unsigned char)ch);
    return s;
}
static vector<string> splitCSV(const string& line) {
    vector<string> out;
    string cur;
    stringstream ss(line);
    while (getline(ss, cur, ',')) out.push_back(trim(cur));
    return out;
}
 
// ------------------------------- input -------------------------------------
bool loadEnrollments(const string& path, Problem& P) {
    ifstream f(path);
    if (!f) return false;
    unordered_map<string, int> sid, cid;
    string line;
    bool first = true;
    while (getline(f, line)) {
        line = trim(line);
        if (line.empty()) continue;
        auto parts = splitCSV(line);
        if (parts.size() < 2) continue;
        if (first) {
            first = false;
            if (lower(line).find("student") != string::npos) continue;  // header
        }
        const string &st = parts[0], &co = parts[1];
        if (st.empty() || co.empty()) continue;
        auto si = sid.find(st);
        if (si == sid.end()) {
            si = sid.emplace(st, P.S()).first;
            P.studentName.push_back(st);
            P.studentCourses.emplace_back();
        }
        auto ci = cid.find(co);
        if (ci == cid.end()) {
            ci = cid.emplace(co, P.V()).first;
            P.courseName.push_back(co);
            P.courseStudents.emplace_back();
        }
        P.courseStudents[ci->second].push_back(si->second);
        P.studentCourses[si->second].push_back(ci->second);
    }
    for (auto& v : P.courseStudents) {
        sort(v.begin(), v.end());
        v.erase(unique(v.begin(), v.end()), v.end());
    }
    for (auto& v : P.studentCourses) {
        sort(v.begin(), v.end());
        v.erase(unique(v.begin(), v.end()), v.end());
    }
    return P.V() > 0;
}
 
bool loadRooms(const string& path, Problem& P) {
    ifstream f(path);
    if (!f) return false;
    string line;
    while (getline(f, line)) {
        line = trim(line);
        if (line.empty()) continue;
        auto parts = splitCSV(line);
        if (parts.size() < 2) continue;
        try {
            int cap = stoi(parts[1]);
            if (cap > 0) P.rooms.push_back({parts[0], cap});
        } catch (...) { /* header line */ }
    }
    return !P.rooms.empty();
}
 
// Conflict graph: edge between two courses if some student takes both.
// Cost = sum over students of k^2 (k = courses per student).
void buildGraph(Problem& P) {
    P.adj.assign(P.V(), {});
    for (int s = 0; s < P.S(); s++) {
        const auto& cs = P.studentCourses[s];
        for (size_t i = 0; i < cs.size(); i++)
            for (size_t j = i + 1; j < cs.size(); j++) {
                P.adj[cs[i]].push_back(cs[j]);
                P.adj[cs[j]].push_back(cs[i]);
            }
    }
    for (auto& a : P.adj) {
        sort(a.begin(), a.end());
        a.erase(unique(a.begin(), a.end()), a.end());
    }
}
 
// ----------------------------- scheduler -----------------------------------
struct Result {
    string algo;
    vector<int> slotOf;          // -1 = unscheduled
    vector<Alloc> alloc;         // rooms per course
    vector<int> unscheduled;
    int penalty = 0;             // back-to-back pairs
    int slotsUsed = 0;           // non-empty slots
    int lastSlot = 0;            // timetable length
    double ms = 0;
};
 
class Scheduler {
    const Problem& P;
    const Config& cfg;
    vector<int> roomsAsc, roomsDesc;
 
    // Try to seat all given courses in rooms of ONE slot.
    // Best-fit single room; otherwise split across the largest free rooms.
    bool allocate(const vector<int>& cs, vector<Alloc>& out) const {
        vector<int> idx(cs.size());
        iota(idx.begin(), idx.end(), 0);
        sort(idx.begin(), idx.end(), [&](int a, int b) {
            return P.size(cs[a]) > P.size(cs[b]);
        });
        vector<char> used(P.rooms.size(), 0);
        out.assign(cs.size(), {});
        for (int i : idx) {
            int need = P.size(cs[i]);
            int best = -1;
            for (int r : roomsAsc)
                if (!used[r] && P.rooms[r].cap >= need) { best = r; break; }
            if (best != -1) {
                used[best] = 1;
                out[i].push_back({best, need});
                continue;
            }
            if (!cfg.allowSplit) return false;
            int rem = need;
            vector<int> taken;
            for (int r : roomsDesc) {
                if (used[r]) continue;
                taken.push_back(r);
                rem -= P.rooms[r].cap;
                if (rem <= 0) break;
            }
            if (rem > 0) return false;
            rem = need;
            for (int r : taken) {
                int seats = min(rem, P.rooms[r].cap);
                out[i].push_back({r, seats});
                used[r] = 1;
                rem -= seats;
            }
        }
        return true;
    }
 
public:
    Scheduler(const Problem& p, const Config& c) : P(p), cfg(c) {
        for (int i = 0; i < (int)P.rooms.size(); i++) roomsAsc.push_back(i);
        roomsDesc = roomsAsc;
        sort(roomsAsc.begin(), roomsAsc.end(),
             [&](int a, int b) { return P.rooms[a].cap < P.rooms[b].cap; });
        sort(roomsDesc.begin(), roomsDesc.end(),
             [&](int a, int b) { return P.rooms[a].cap > P.rooms[b].cap; });
    }
 
    // useDsatur = true  -> DSATUR (dynamic order by saturation degree)
    // useDsatur = false -> Welsh-Powell (static order by degree)
    Result run(bool useDsatur) {
        auto t0 = chrono::steady_clock::now();
        const int V = P.V(), T = cfg.slots(), spd = cfg.spd;
 
        Result R;
        R.algo = useDsatur ? "DSATUR" : "Welsh-Powell";
        R.slotOf.assign(V, -1);
        R.alloc.assign(V, {});
 
        vector<vector<int>> cnt(V, vector<int>(T, 0));        // neighbours per slot
        vector<int> sat(V, 0);                                // distinct slots around v
        vector<vector<uint8_t>> occ(P.S(), vector<uint8_t>(T, 0));
        vector<vector<uint8_t>> dayCnt(P.S(), vector<uint8_t>(cfg.days, 0));
        vector<vector<int>> slotCourses(T);
        vector<char> done(V, 0);
 
        auto key = [&](int v) {
            return make_tuple(sat[v], (int)P.adj[v].size(), P.size(v), -v);
        };
        set<tuple<int, int, int, int>> pq;
        vector<int> order;
        if (useDsatur) {
            for (int v = 0; v < V; v++) pq.insert(key(v));
        } else {
            order.resize(V);
            iota(order.begin(), order.end(), 0);
            sort(order.begin(), order.end(), [&](int a, int b) {
                if (P.adj[a].size() != P.adj[b].size())
                    return P.adj[a].size() > P.adj[b].size();
                if (P.size(a) != P.size(b)) return P.size(a) > P.size(b);
                return a < b;
            });
        }
 
        int maxUsed = -1;
        for (int step = 0; step < V; step++) {
            int v;
            if (useDsatur) {
                auto it = prev(pq.end());
                v = -get<3>(*it);
                pq.erase(it);
            } else {
                v = order[step];
            }
            done[v] = 1;
 
            // ---- choose the best feasible slot ----
            int bestT = -1, bestPen = INT_MAX;
            for (int t = 0; t < T; t++) {
                if (t > maxUsed + 1 && bestT != -1) break;  // stay compact
                if (cnt[v][t] > 0) continue;                 // clash (hard)
                int d = t / spd;
                bool ok = true;
                for (int s : P.courseStudents[v])            // per-day cap (hard)
                    if (dayCnt[s][d] >= cfg.maxPerDay) { ok = false; break; }
                if (!ok) continue;
                vector<int> cs = slotCourses[t];             // rooms (hard)
                cs.push_back(v);
                vector<Alloc> tmp;
                if (!allocate(cs, tmp)) continue;
                int pos = t % spd, pen = 0;                  // back-to-back (soft)
                for (int s : P.courseStudents[v]) {
                    if (pos > 0 && occ[s][t - 1]) pen++;
                    if (pos < spd - 1 && occ[s][t + 1]) pen++;
                }
                if (pen < bestPen) { bestPen = pen; bestT = t; }
            }
 
            if (bestT == -1) { R.unscheduled.push_back(v); continue; }
 
            // ---- commit ----
            R.slotOf[v] = bestT;
            R.penalty += bestPen;
            maxUsed = max(maxUsed, bestT);
            slotCourses[bestT].push_back(v);
            vector<Alloc> fin;
            allocate(slotCourses[bestT], fin);
            for (size_t i = 0; i < slotCourses[bestT].size(); i++)
                R.alloc[slotCourses[bestT][i]] = fin[i];
            int d = bestT / spd;
            for (int s : P.courseStudents[v]) { occ[s][bestT] = 1; dayCnt[s][d]++; }
 
            for (int u : P.adj[v]) {
                if (done[u]) continue;
                if (useDsatur) pq.erase(key(u));
                if (cnt[u][bestT]++ == 0) sat[u]++;
                if (useDsatur) pq.insert(key(u));
            }
        }
 
        for (int t = 0; t < T; t++)
            if (!slotCourses[t].empty()) { R.slotsUsed++; R.lastSlot = t + 1; }
        R.ms = chrono::duration<double, milli>(chrono::steady_clock::now() - t0).count();
        return R;
    }
};
 
// ----------------------------- verifier ------------------------------------
// Independent check of the finished timetable, using only the raw enrollments.
bool verify(const Problem& P, const Config& cfg, const Result& R, vector<string>& errs) {
    errs.clear();
    // student-level: clashes and per-day limit
    for (int s = 0; s < P.S(); s++) {
        vector<int> slots;
        for (int c : P.studentCourses[s])
            if (R.slotOf[c] >= 0) slots.push_back(R.slotOf[c]);
        sort(slots.begin(), slots.end());
        map<int, int> perDay;
        for (size_t i = 0; i < slots.size(); i++) {
            if (i > 0 && slots[i] == slots[i - 1])
                errs.push_back("Clash: student " + P.studentName[s] + " has two exams in slot " + to_string(slots[i]));
            if (++perDay[slots[i] / cfg.spd] > cfg.maxPerDay)
                errs.push_back("Too many exams on one day for student " + P.studentName[s]);
        }
    }
    // room-level
    set<pair<int, int>> usedRoomSlot;
    for (int c = 0; c < P.V(); c++) {
        if (R.slotOf[c] < 0) continue;
        int seated = 0;
        for (auto [r, seats] : R.alloc[c]) {
            if (seats > P.rooms[r].cap)
                errs.push_back("Room " + P.rooms[r].name + " over capacity");
            if (!usedRoomSlot.insert({R.slotOf[c], r}).second)
                errs.push_back("Room " + P.rooms[r].name + " double-booked in slot " + to_string(R.slotOf[c]));
            seated += seats;
        }
        if (seated != P.size(c))
            errs.push_back("Course " + P.courseName[c] + " is not fully seated");
    }
    return errs.empty();
}
 
// ----------------------------- output --------------------------------------
string slotLabel(int t, const Config& cfg) {
    return "Day " + to_string(t / cfg.spd + 1) + " Slot " + to_string(t % cfg.spd + 1);
}
string roomsText(const Problem& P, const Alloc& a) {
    string s;
    for (size_t i = 0; i < a.size(); i++) {
        if (i) s += "+";
        s += P.rooms[a[i].first].name + ":" + to_string(a[i].second);
    }
    return s;
}
 
void writeOutputs(const Problem& P, const Config& cfg, const Result& R) {
    ofstream f("schedule.csv");
    f << "Course,Students,Day,Slot,Rooms\n";
    vector<int> ord(P.V());
    iota(ord.begin(), ord.end(), 0);
    sort(ord.begin(), ord.end(), [&](int a, int b) {
        int sa = R.slotOf[a] < 0 ? INT_MAX : R.slotOf[a];
        int sb = R.slotOf[b] < 0 ? INT_MAX : R.slotOf[b];
        return sa != sb ? sa < sb : a < b;
    });
    for (int c : ord) {
        f << P.courseName[c] << "," << P.size(c) << ",";
        if (R.slotOf[c] < 0) f << "UNSCHEDULED,,\n";
        else f << R.slotOf[c] / cfg.spd + 1 << "," << R.slotOf[c] % cfg.spd + 1
               << "," << roomsText(P, R.alloc[c]) << "\n";
    }
    ofstream g("student_schedule.csv");
    g << "StudentID,Course,Day,Slot\n";
    for (int s = 0; s < P.S(); s++) {
        vector<pair<int, int>> e;
        for (int c : P.studentCourses[s]) e.push_back({R.slotOf[c], c});
        sort(e.begin(), e.end());
        for (auto [t, c] : e) {
            g << P.studentName[s] << "," << P.courseName[c] << ",";
            if (t < 0) g << "UNSCHEDULED,\n";
            else g << t / cfg.spd + 1 << "," << t % cfg.spd + 1 << "\n";
        }
    }
}
 
void printSummary(const Problem& P, const Config& cfg, const Result& R, bool ok) {
    cout << left << setw(14) << R.algo
         << " slots used: " << setw(4) << R.slotsUsed
         << " timetable length: " << setw(4) << R.lastSlot
         << " unscheduled: " << setw(4) << R.unscheduled.size()
         << " back-to-back: " << setw(5) << R.penalty
         << " time: " << fixed << setprecision(1) << setw(8) << R.ms << " ms"
         << "  verified: " << (ok ? "PASS" : "FAIL") << "\n";
    (void)P; (void)cfg;
}
 
void printTimetable(const Problem& P, const Config& cfg, const Result& R, int maxSlots) {
    vector<vector<int>> bySlot(cfg.slots());
    for (int c = 0; c < P.V(); c++)
        if (R.slotOf[c] >= 0) bySlot[R.slotOf[c]].push_back(c);
    int shown = 0;
    for (int t = 0; t < cfg.slots() && shown < maxSlots; t++) {
        if (bySlot[t].empty()) continue;
        shown++;
        cout << "\n" << slotLabel(t, cfg) << "  (" << bySlot[t].size() << " exams)\n";
        for (int c : bySlot[t])
            cout << "   " << setw(8) << left << P.courseName[c] << setw(6) << P.size(c)
                 << roomsText(P, R.alloc[c]) << "\n";
    }
    if (shown == maxSlots) cout << "\n... (full timetable in schedule.csv)\n";
}
 
// --------------------------- data generator --------------------------------
void generate(int students, int courses, unsigned seed) {
    mt19937 rng(seed);
    uniform_real_distribution<double> U(0.0, 1.0);
    ofstream f("enrollments.csv");
    f << "StudentID,CourseCode\n";
    for (int s = 1; s <= students; s++) {
        int k = 4 + (int)(rng() % 3);  // 4..6 courses
        set<int> chosen;
        int guard = 0;
        while ((int)chosen.size() < min(k, courses) && guard++ < 1000) {
            double u = U(rng);
            int c = min(courses - 1, (int)(courses * u * u));  // popular courses first
            chosen.insert(c);
        }
        for (int c : chosen)
            f << "S" << setfill('0') << setw(5) << s << ",C" << setw(3) << c + 1 << setfill(' ') << "\n";
    }
    ofstream r("rooms.csv");
    r << "RoomName,Capacity\n";
    for (int i = 1; i <= max(3, students / 300); i++) r << "Hall-" << i << ",200\n";
    for (int i = 1; i <= max(4, students / 150); i++) r << "Room-" << i << ",100\n";
    for (int i = 1; i <= max(6, students / 100); i++) r << "Class-" << i << ",60\n";
    for (int i = 1; i <= max(6, students / 100); i++) r << "Lab-" << i << ",40\n";
    cout << "Wrote enrollments.csv and rooms.csv (" << students << " students, "
         << courses << " courses)\n";
}
 
// -------------------------------- main -------------------------------------
int main(int argc, char** argv) {
    if (argc >= 4 && string(argv[1]) == "gen") {
        generate(atoi(argv[2]), atoi(argv[3]), argc > 4 ? (unsigned)atoi(argv[4]) : 42u);
        return 0;
    }
    if (argc < 4 || string(argv[1]) != "run") {
        cout << "Usage:\n"
             << "  " << argv[0] << " gen <students> <courses> [seed]\n"
             << "  " << argv[0] << " run <enrollments.csv> <rooms.csv> [days] [slotsPerDay] [maxPerDay] [allowSplit 1/0]\n";
        return 1;
    }
    Config cfg;
    if (argc > 4) cfg.days = atoi(argv[4]);
    if (argc > 5) cfg.spd = atoi(argv[5]);
    if (argc > 6) cfg.maxPerDay = atoi(argv[6]);
    if (argc > 7) cfg.allowSplit = atoi(argv[7]) != 0;
    if (cfg.days < 1 || cfg.spd < 1 || cfg.maxPerDay < 1) { cerr << "Invalid config\n"; return 1; }
 
    Problem P;
    if (!loadEnrollments(argv[2], P)) { cerr << "Cannot read enrollments: " << argv[2] << "\n"; return 1; }
    if (!loadRooms(argv[3], P)) { cerr << "Cannot read rooms: " << argv[3] << "\n"; return 1; }
 
    auto t0 = chrono::steady_clock::now();
    buildGraph(P);
    double gms = chrono::duration<double, milli>(chrono::steady_clock::now() - t0).count();
    size_t edges = 0;
    for (auto& a : P.adj) edges += a.size();
    int seats = 0;
    for (auto& r : P.rooms) seats += r.cap;
 
    cout << "Students: " << P.S() << "   Courses: " << P.V() << "   Conflict edges: " << edges / 2
         << "   Graph build: " << fixed << setprecision(1) << gms << " ms\n"
         << "Rooms: " << P.rooms.size() << " (" << seats << " seats per slot)   Slots: "
         << cfg.slots() << " (" << cfg.days << " days x " << cfg.spd << ")   Max exams/student/day: "
         << cfg.maxPerDay << "   Room splitting: " << (cfg.allowSplit ? "on" : "off") << "\n\n";
 
    Scheduler sch(P, cfg);
    Result dsat = sch.run(true);
    Result wp = sch.run(false);
    vector<string> e1, e2;
    bool ok1 = verify(P, cfg, dsat, e1);
    bool ok2 = verify(P, cfg, wp, e2);
 
    printSummary(P, cfg, dsat, ok1);
    printSummary(P, cfg, wp, ok2);
    for (size_t i = 0; i < min<size_t>(5, e1.size()); i++) cout << "  [DSATUR error] " << e1[i] << "\n";
    for (size_t i = 0; i < min<size_t>(5, e2.size()); i++) cout << "  [WP error] " << e2[i] << "\n";
 
    if (!dsat.unscheduled.empty()) {
        cout << "\nUnscheduled (DSATUR) - add slots/rooms or enable room splitting: ";
        for (size_t i = 0; i < min<size_t>(10, dsat.unscheduled.size()); i++)
            cout << P.courseName[dsat.unscheduled[i]] << " ";
        cout << "\n";
    }
 
    writeOutputs(P, cfg, dsat);
    cout << "\nWrote schedule.csv and student_schedule.csv (DSATUR result)\n";
    printTimetable(P, cfg, dsat, 3);
    return 0;
}