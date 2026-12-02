(ns jolt-fuzz.main
  "Command line: fuzz, shrink, report.

    bb fuzz   :seed 1 :batches 20 :size 400 :out out/run-1
    bb shrink :out out/run-1
    bb report :out out/run-1

  fuzz writes divergences.edn (one map per line: the form, both results, the
  bucket and the documented rule that matched, if any) and stats.edn. shrink
  picks representatives of each undocumented divergence and writes
  shrunk.edn. report groups the shrunk forms and writes catalog.md."
  (:require [jolt-fuzz.gen :as gen]
            [jolt-fuzz.exec :as exec]
            [jolt-fuzz.compare :as cmp]
            [jolt-fuzz.shrink :as shrink]
            [babashka.fs :as fs]
            [clojure.edn :as edn]
            [clojure.string :as str]))

(defn- read-lines [f]
  (if (fs/exists? f)
    (mapv #(edn/read-string {:readers *data-readers* :default tagged-literal} %)
          (remove str/blank? (str/split-lines (slurp f))))
    []))

(defn- append-lines [f xs]
  (spit f (apply str (map #(str (pr-str %) "\n") xs)) :append true))

(defn- head-of [form-str]
  (try (let [f (read-string form-str)]
         (if (seq? f)
           (let [h (first f)]
             (if (and (= h 'let) (seq? (last f))) (str "let/" (first (last f))) (str h)))
           "literal"))
       (catch Exception _ "unreadable")))

(defn run-one-batch [seed size dir]
  (let [lines (gen/batch seed size)
        work (str dir "/work/" seed)
        _ (fs/create-dirs work)
        batch (str work "/batch.edn")
        _ (spit batch (str (str/join "\n" lines) "\n"))
        jvm (future (exec/run-batch :jvm batch size work))
        jolt (future (exec/run-batch :jolt batch size work))
        jvm @jvm jolt @jolt
        divs (keep-indexed
              (fn [i line]
                (when-let [c (cmp/classify line (jvm i) (jolt i))]
                  (merge c {:seed seed :i i :form line :jvm (jvm i) :jolt (jolt i)
                            :head (head-of line)})))
              lines)]
    {:seed seed :forms size :divergences (vec divs)
     :hangs {:jvm (count (filter #(= "!HANG" %) (vals jvm)))
             :jolt (count (filter #(= "!HANG" %) (vals jolt)))}}))

(defn fuzz [{:keys [seed batches size out parallel] :or {seed 1 batches 10 size 400 parallel 3}}]
  (fs/create-dirs out)
  (let [div-file (str out "/divergences.edn")
        seeds (range seed (+ seed batches))]
    (doseq [group (partition-all parallel seeds)]
      (let [results (mapv deref (mapv #(future (run-one-batch % size out)) group))]
        (doseq [r results]
          (append-lines div-file (:divergences r))
          (append-lines (str out "/stats.edn")
                        [{:seed (:seed r) :forms (:forms r) :hangs (:hangs r)
                          :divergences (count (:divergences r))
                          :by-bucket (frequencies (map :bucket (:divergences r)))
                          :documented (frequencies (keep :rule (:divergences r)))}])
          (println (format "seed %d: %d divergences %s" (:seed r) (count (:divergences r))
                           (pr-str (frequencies (map (juxt :bucket :rule) (:divergences r)))))))))))

(defn reclassify
  "Re-apply the current rules to a run's stored divergences, without running
  anything again."
  [{:keys [out]}]
  (let [f (str out "/divergences.edn")
        ds (read-lines f)
        re (keep (fn [d] (when-let [c (cmp/classify (:form d) (:jvm d) (:jolt d))] (merge d c))) ds)]
    (spit f (apply str (map #(str (pr-str %) "\n") re)))
    (println (count ds) "->" (count re) "divergences;"
             (count (remove #(or (:rule %) (:known %)) re)) "undocumented and not yet cataloged")))

(defn- signature [d] [(:bucket d) (:head d)])

(defn shrink-all [{:keys [out per-signature severity] :or {per-signature 2 severity :high}}]
  (let [divs (->> (read-lines (str out "/divergences.edn"))
                  (remove #(or (:rule %) (:known %)))
                  (filter #(or (= severity :all) (= severity (:severity %)))))
        groups (group-by signature divs)
        done (set (map :signature (read-lines (str out "/shrunk.edn"))))]
    (println (count divs) "undocumented divergences in" (count groups) "signatures")
    (doseq [[sig ds] (sort-by (comp - count val) groups)
            :when (not (done sig))
            d (take per-signature (sort-by (comp count :form) ds))]
      (let [r (shrink/shrink (:form d) (:bucket d) (str out "/shrink/" (hash [sig (:form d)])))]
        (append-lines (str out "/shrunk.edn")
                      [(merge r {:signature sig :hits (count ds) :original (:form d)
                                 :original-jvm (:jvm d) :original-jolt (:jolt d)})])
        (println (pr-str sig) "->" (:form r))))))

(defn report [{:keys [out]}]
  (let [shrunk (read-lines (str out "/shrunk.edn"))
        stats (read-lines (str out "/stats.edn"))
        uniq (vals (group-by :form shrunk))
        entries (sort-by (juxt (comp str :bucket first) (comp count :form first)) uniq)]
    (spit (str out "/catalog.md")
          (str "# Divergences\n\n"
               "Forms: " (reduce + (map :forms stats)) ", divergences: "
               (reduce + (map :divergences stats)) "\n\n"
               "Documented (filtered): "
               (pr-str (apply merge-with + (map :documented stats))) "\n\n"
               (str/join
                "\n"
                (for [[e & more] entries]
                  (str "## " (name (:bucket e)) " — `" (:form e) "`\n\n"
                       "- JVM:  `" (:jvm e) "`\n"
                       "- jolt: `" (:jolt e) "`\n"
                       "- signatures: " (str/join ", " (map (comp pr-str :signature) (cons e more)))
                       ", raw hits " (reduce + (map :hits (cons e more))) "\n"
                       "- example: `" (:original e) "`\n")))))
    (println "wrote" (str out "/catalog.md") "with" (count entries) "entries")))

(defn -main [cmd & args]
  (let [opts (into {} (map (fn [[k v]] [(keyword (subs k 1)) (edn/read-string v)]) (partition 2 args)))
        opts (update opts :out str)]
    (case cmd
      "fuzz" (fuzz opts)
      "reclassify" (reclassify opts)
      "shrink" (shrink-all opts)
      "report" (report opts))
    (shutdown-agents)))
